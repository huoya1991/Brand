package com.lxj.brandcollateral.goods.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lxj.brandcollateral.common.api.ErrorCode;
import com.lxj.brandcollateral.common.api.PageResult;
import com.lxj.brandcollateral.common.exception.BizException;
import com.lxj.brandcollateral.common.file.FileStorageService;
import com.lxj.brandcollateral.goods.dto.AuditRequest;
import com.lxj.brandcollateral.goods.dto.GoodsChildView;
import com.lxj.brandcollateral.goods.dto.GoodsDetail;
import com.lxj.brandcollateral.goods.dto.GoodsImageRow;
import com.lxj.brandcollateral.goods.dto.GoodsOptions;
import com.lxj.brandcollateral.goods.dto.GoodsQuery;
import com.lxj.brandcollateral.goods.dto.GoodsRow;
import com.lxj.brandcollateral.goods.dto.GoodsSaveRequest;
import com.lxj.brandcollateral.goods.dto.GoodsStats;
import com.lxj.brandcollateral.goods.entity.Goods;
import com.lxj.brandcollateral.goods.entity.GoodsImage;
import com.lxj.brandcollateral.goods.entity.GoodsSubRel;
import com.lxj.brandcollateral.goods.mapper.GoodsImageMapper;
import com.lxj.brandcollateral.goods.mapper.GoodsMapper;
import com.lxj.brandcollateral.goods.mapper.GoodsSubRelMapper;
import com.lxj.brandcollateral.security.LoginUser;
import com.lxj.brandcollateral.store.entity.StoreGoodsRel;
import com.lxj.brandcollateral.store.mapper.StoreGoodsRelMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class GoodsService {

    private static final int MAX_PAGE_SIZE = 50;
    private static final int NO_RETRY = 3;
    private static final long MAX_IMAGE_SIZE = 5L * 1024 * 1024;
    private static final Set<String> IMAGE_TYPES = Set.of("image/jpeg", "image/png");

    private final GoodsMapper goodsMapper;
    private final GoodsSubRelMapper goodsSubRelMapper;
    private final StoreGoodsRelMapper storeGoodsRelMapper;
    private final GoodsImageMapper goodsImageMapper;
    private final FileStorageService fileStorageService;

    public GoodsService(GoodsMapper goodsMapper, GoodsSubRelMapper goodsSubRelMapper,
                        StoreGoodsRelMapper storeGoodsRelMapper, GoodsImageMapper goodsImageMapper,
                        FileStorageService fileStorageService) {
        this.goodsMapper = goodsMapper;
        this.goodsSubRelMapper = goodsSubRelMapper;
        this.storeGoodsRelMapper = storeGoodsRelMapper;
        this.goodsImageMapper = goodsImageMapper;
        this.fileStorageService = fileStorageService;
    }

    public PageResult<GoodsRow> page(GoodsQuery query) {
        int pageNo = query.getPage() == null || query.getPage() < 1 ? 1 : query.getPage();
        int size = query.getSize() == null || query.getSize() < 1 ? 10 : Math.min(query.getSize(), MAX_PAGE_SIZE);

        LambdaQueryWrapper<Goods> wrapper = Wrappers.lambdaQuery();
        wrapper.notInSql(Goods::getId, "SELECT child_id FROM goods_sub_rel");
        if (StringUtils.hasText(query.getKeyword())) {
            String kw = query.getKeyword().trim();
            wrapper.and(w -> w.like(Goods::getGoodsName, kw).or().like(Goods::getGoodsNo, kw));
        }
        wrapper.eq(StringUtils.hasText(query.getMode()), Goods::getMode, query.getMode())
                .eq(StringUtils.hasText(query.getGoodsType()), Goods::getGoodsType, query.getGoodsType())
                .eq(StringUtils.hasText(query.getAuditStatus()), Goods::getAuditStatus, query.getAuditStatus())
                .eq(StringUtils.hasText(query.getShelfStatus()), Goods::getShelfStatus, query.getShelfStatus())
                .orderByDesc(Goods::getUpdatedAt)
                .orderByDesc(Goods::getId);

        Page<Goods> result = goodsMapper.selectPage(new Page<>(pageNo, size), wrapper);
        List<Long> ids = result.getRecords().stream().map(Goods::getId).toList();
        Map<Long, Long> childCounts = countChildren(ids);
        Map<Long, String> firstImages = firstImageMap(ids);

        List<GoodsRow> rows = result.getRecords().stream().map(g -> new GoodsRow(
                g.getId(), g.getGoodsNo(), g.getGoodsName(), g.getMode(), g.getArea(), g.getTags(),
                g.getGoodsType(), g.getMaterial(), g.getWidthMm(), g.getHeightMm(), g.getPrice(), g.getUnit(),
                g.getRemark(), g.getAuditStatus(), g.getShelfStatus(), isTrue(g.getRejected()), g.getRejectNote(),
                childCounts.getOrDefault(g.getId(), 0L), firstImages.get(g.getId()), g.getUpdatedAt())).toList();
        return new PageResult<>(result.getTotal(), rows);
    }

    public GoodsStats stats() {
        long total = goodsMapper.selectCount(countBase());
        long pending = goodsMapper.selectCount(countBase().eq(Goods::getAuditStatus, "unaudited"));
        long onShelf = goodsMapper.selectCount(countBase().eq(Goods::getShelfStatus, "onshelf"));
        long offShelf = goodsMapper.selectCount(countBase()
                .eq(Goods::getShelfStatus, "offshelf").eq(Goods::getAuditStatus, "audited"));
        return new GoodsStats(total, pending, onShelf, offShelf, LocalDateTime.now());
    }

    private LambdaQueryWrapper<Goods> countBase() {
        return Wrappers.<Goods>lambdaQuery().notInSql(Goods::getId, "SELECT child_id FROM goods_sub_rel");
    }

    public GoodsDetail detail(Long id) {
        Goods g = requireGoods(id);
        List<String> storeNos = storeGoodsRelMapper.selectList(
                        Wrappers.<StoreGoodsRel>lambdaQuery().eq(StoreGoodsRel::getGoodsId, id))
                .stream().map(StoreGoodsRel::getStoreNo).toList();
        List<GoodsChildView> children = goodsMapper.selectChildren(id).stream().map(m -> new GoodsChildView(
                toLong(v(m, "id")), str(v(m, "goodsNo")), str(v(m, "goodsName")), str(v(m, "goodsType")),
                str(v(m, "material")), toInt(v(m, "widthMm")), toInt(v(m, "heightMm")),
                toDecimal(v(m, "price")), str(v(m, "unit")), str(v(m, "auditStatus")), str(v(m, "shelfStatus"))))
                .toList();
        return new GoodsDetail(g.getId(), g.getGoodsNo(), g.getGoodsName(), g.getMode(), g.getArea(), g.getTags(),
                g.getGoodsType(), g.getMaterial(), g.getCraft(), g.getFactoryMaterial(), g.getFactoryCraft(),
                g.getWidthMm(), g.getWidthOp(), g.getHeightMm(), g.getHeightOp(), g.getWeightG(), g.getPrice(), g.getUnit(),
                isTrue(g.getNeedInstall()), g.getArriveExtendDays(), g.getMinQty(), isTrue(g.getSuperMember()),
                g.getDiscountRate(), g.getSpecialColor(), g.getProductParams(), g.getCheckCode(),
                splitText(g.getCustomText()), isTrue(g.getNeedUpload()), g.getRemark(), g.getBelong(),
                g.getAuditStatus(), isTrue(g.getRejected()), g.getRejectNote(), g.getShelfStatus(),
                g.getSupplierId(), storeNos, imagesOf(id), children, g.getCreatedAt(), g.getUpdatedAt());
    }

    public GoodsOptions options() {
        List<GoodsOptions.StoreOption> stores = goodsMapper.selectStoreOptions().stream()
                .map(m -> new GoodsOptions.StoreOption(str(v(m, "storeNo")), str(v(m, "storeName")))).toList();
        List<String> tags = goodsMapper.selectTagNames();
        List<GoodsOptions.GoodsOption> pool = goodsMapper.selectGoodsPool().stream()
                .map(m -> new GoodsOptions.GoodsOption(toLong(v(m, "id")), str(v(m, "label")))).toList();
        return new GoodsOptions(stores, tags, pool);
    }

    @Transactional
    public Long create(GoodsSaveRequest request, LoginUser user) {
        Goods g = new Goods();
        applyFields(g, request);
        g.setGoodsType(normalizeType(request.getGoodsType()));
        g.setAuditStatus("unaudited");
        g.setShelfStatus("offshelf");
        g.setRejected(0);
        g.setVersion(0);
        g.setSupplierId("supplier".equals(user.getRoleCode()) ? user.getSupplierId() : null);
        g.setCreatedBy(user.getId());
        g.setUpdatedBy(user.getId());
        for (int attempt = 0; attempt < NO_RETRY; attempt++) {
            g.setGoodsNo(nextGoodsNo());
            try {
                goodsMapper.insert(g);
                saveImages(g.getId(), request.getImages());
                return g.getId();
            } catch (DuplicateKeyException e) {
                // 编号并发占用，重新取号
            }
        }
        throw new BizException(ErrorCode.CONFLICT, "物料编号生成冲突，请重试");
    }

    @Transactional
    public void update(Long id, GoodsSaveRequest request, LoginUser user) {
        Goods g = requireGoods(id);
        if ("onshelf".equals(g.getShelfStatus())) {
            throw new BizException(ErrorCode.CONFLICT, "已上架物料不可编辑");
        }
        if ("audited".equals(g.getAuditStatus())) {
            throw new BizException(ErrorCode.CONFLICT, "已审核物料不可编辑");
        }
        applyFields(g, request);
        g.setGoodsType(normalizeType(request.getGoodsType()));
        g.setRejected(0);
        g.setRejectNote(null);
        g.setUpdatedBy(user.getId());
        goodsMapper.updateById(g);
        saveImages(id, request.getImages());
    }

    @Transactional
    public void delete(Long id) {
        Goods g = requireGoods(id);
        if ("onshelf".equals(g.getShelfStatus())) {
            throw new BizException(ErrorCode.CONFLICT, "已上架物料不可删除，请先下架");
        }
        for (GoodsImage img : goodsImageMapper.selectList(Wrappers.<GoodsImage>lambdaQuery()
                .eq(GoodsImage::getGoodsId, id))) {
            fileStorageService.delete(img.getObjectKey());
        }
        goodsImageMapper.delete(Wrappers.<GoodsImage>lambdaQuery().eq(GoodsImage::getGoodsId, id));
        goodsMapper.deleteById(id);
    }

    public GoodsImageRow uploadImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "请选择要上传的图片");
        }
        if (!IMAGE_TYPES.contains(file.getContentType())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "样图仅支持 JPG / PNG 格式");
        }
        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new BizException(ErrorCode.BAD_REQUEST, "单张图片不能超过 5MB");
        }
        FileStorageService.StoredFile stored = fileStorageService.store(file, "goods");
        return new GoodsImageRow(null, stored.objectKey(), "/uploads/" + stored.objectKey());
    }

    private List<GoodsImageRow> imagesOf(Long goodsId) {
        return goodsImageMapper.selectList(Wrappers.<GoodsImage>lambdaQuery()
                        .eq(GoodsImage::getGoodsId, goodsId)
                        .orderByAsc(GoodsImage::getSort).orderByAsc(GoodsImage::getId))
                .stream().map(img -> new GoodsImageRow(img.getId(), img.getObjectKey(),
                        "/uploads/" + img.getObjectKey())).toList();
    }

    /**
     * 保存物料样图：删除已移除的旧图并清理文件，按提交顺序重新落库。
     */
    private void saveImages(Long goodsId, List<String> objectKeys) {
        List<GoodsImage> old = goodsImageMapper.selectList(Wrappers.<GoodsImage>lambdaQuery()
                .eq(GoodsImage::getGoodsId, goodsId));
        List<String> keep = objectKeys == null ? List.of()
                : objectKeys.stream().filter(StringUtils::hasText).distinct().toList();
        for (GoodsImage img : old) {
            if (!keep.contains(img.getObjectKey())) {
                fileStorageService.delete(img.getObjectKey());
            }
        }
        goodsImageMapper.delete(Wrappers.<GoodsImage>lambdaQuery().eq(GoodsImage::getGoodsId, goodsId));
        int sort = 0;
        for (String key : keep) {
            GoodsImage img = new GoodsImage();
            img.setGoodsId(goodsId);
            img.setObjectKey(key);
            img.setSort(sort++);
            goodsImageMapper.insert(img);
        }
    }

    private Map<Long, String> firstImageMap(List<Long> ids) {
        Map<Long, String> map = new HashMap<>();
        if (ids.isEmpty()) {
            return map;
        }
        for (Map<String, Object> row : goodsImageMapper.selectByGoodsIds(ids)) {
            Long gid = toLong(v(row, "goodsId"));
            String key = str(v(row, "objectKey"));
            if (!map.containsKey(gid)) {
                map.put(gid, "/uploads/" + key);
            }
        }
        return map;
    }

    @Transactional
    public void audit(Long id, AuditRequest request, LoginUser user) {
        Goods g = requireGoods(id);
        if (!"unaudited".equals(g.getAuditStatus())) {
            throw new BizException(ErrorCode.CONFLICT, "该物料已审核");
        }
        if (request.isApprove()) {
            g.setAuditStatus("audited");
            g.setRejected(0);
            g.setRejectNote(null);
            g.setAuditBy(user.getId());
            g.setAuditAt(LocalDateTime.now());
        } else {
            g.setAuditStatus("unaudited");
            g.setRejected(1);
            g.setShelfStatus("offshelf");
            g.setRejectNote(StringUtils.hasText(request.getRejectNote())
                    ? request.getRejectNote().trim() : "不符合规范，请修改后重新提交");
        }
        goodsMapper.updateById(g);
    }

    public void publish(Long id) {
        Goods g = requireGoods(id);
        if (!"audited".equals(g.getAuditStatus())) {
            throw new BizException(ErrorCode.CONFLICT, "未审核物料不可上架");
        }
        g.setShelfStatus("onshelf");
        goodsMapper.updateById(g);
    }

    public void offline(Long id) {
        Goods g = requireGoods(id);
        g.setShelfStatus("offshelf");
        goodsMapper.updateById(g);
    }

    @Transactional
    public int batchPass(LoginUser user) {
        return goodsMapper.update(null, Wrappers.<Goods>lambdaUpdate()
                .set(Goods::getAuditStatus, "audited")
                .set(Goods::getRejected, 0)
                .set(Goods::getAuditBy, user.getId())
                .set(Goods::getAuditAt, LocalDateTime.now())
                .eq(Goods::getAuditStatus, "unaudited"));
    }

    @Transactional
    public int batchPublish() {
        return goodsMapper.update(null, Wrappers.<Goods>lambdaUpdate()
                .set(Goods::getShelfStatus, "onshelf")
                .eq(Goods::getAuditStatus, "audited")
                .eq(Goods::getShelfStatus, "offshelf"));
    }

    @Transactional
    public int batchOffline() {
        return goodsMapper.update(null, Wrappers.<Goods>lambdaUpdate()
                .set(Goods::getShelfStatus, "offshelf")
                .eq(Goods::getShelfStatus, "onshelf"));
    }

    @Transactional
    public void relateStores(Long id, List<String> storeNos, LoginUser user) {
        requireGoods(id);
        storeGoodsRelMapper.delete(Wrappers.<StoreGoodsRel>lambdaQuery().eq(StoreGoodsRel::getGoodsId, id));
        if (storeNos != null) {
            for (String storeNo : storeNos.stream().filter(StringUtils::hasText).distinct().toList()) {
                StoreGoodsRel rel = new StoreGoodsRel();
                rel.setStoreNo(storeNo.trim());
                rel.setGoodsId(id);
                rel.setSource("goods");
                rel.setCreatedBy(user.getId());
                storeGoodsRelMapper.insert(rel);
            }
        }
    }

    @Transactional
    public void relateChildren(Long id, List<Long> childIds) {
        requireGoods(id);
        goodsSubRelMapper.delete(Wrappers.<GoodsSubRel>lambdaQuery().eq(GoodsSubRel::getParentId, id));
        if (childIds != null) {
            List<Long> clean = childIds.stream().filter(c -> c != null && !c.equals(id)).distinct().toList();
            int sort = 0;
            for (Long childId : clean) {
                GoodsSubRel rel = new GoodsSubRel();
                rel.setParentId(id);
                rel.setChildId(childId);
                rel.setSort(sort++);
                goodsSubRelMapper.insert(rel);
            }
        }
    }

    private void applyFields(Goods g, GoodsSaveRequest r) {
        g.setGoodsName(r.getName().trim());
        g.setMode(trimToNull(r.getMode()));
        g.setArea(trimToNull(r.getArea()));
        g.setTags(trimToNull(r.getTags()));
        g.setMaterial(trimToNull(r.getMat()));
        g.setCraft(trimToNull(r.getCraft()));
        g.setFactoryMaterial(trimToNull(r.getFmat()));
        g.setFactoryCraft(trimToNull(r.getFcraft()));
        g.setWidthMm(r.getWidth());
        g.setWidthOp(normalizeOp(r.getWidthOp()));
        g.setHeightMm(r.getHeight());
        g.setHeightOp(normalizeOp(r.getHeightOp()));
        g.setWeightG(r.getWeight());
        g.setPrice(r.getPrice());
        g.setUnit(r.getUnit().trim());
        g.setNeedInstall(toInt(r.getInstall()));
        g.setArriveExtendDays(r.getDays() == null ? 0 : r.getDays());
        g.setMinQty(r.getMoq() == null ? BigDecimal.ONE : r.getMoq());
        g.setSuperMember(toInt(r.getSuperVip()));
        g.setDiscountRate(r.getDisc());
        g.setSpecialColor(trimToNull(r.getColor()));
        g.setProductParams(trimToNull(r.getParam()));
        g.setCheckCode(trimToNull(r.getChk() == null ? null : (r.getChk() ? "是" : "否")));
        List<String> ctexts = r.getCtexts() == null ? List.of()
                : r.getCtexts().stream().filter(StringUtils::hasText).toList();
        g.setCustomText(ctexts.isEmpty() ? null : String.join(",", ctexts));
        g.setNeedUpload(toInt(r.getCfile()));
        g.setRemark(trimToNull(r.getRemark()));
        g.setBelong(StringUtils.hasText(r.getBelong()) ? r.getBelong().trim() : "国内");
    }

    private String normalizeType(String type) {
        return "custom".equals(type) ? "custom" : "regular";
    }

    private String normalizeOp(String op) {
        return "GT".equals(op) || "GE".equals(op) ? op : "EQ";
    }

    private String nextGoodsNo() {
        long seq = goodsMapper.maxGoodsNoSeq() + 1;
        return "WL-" + seq;
    }

    private Map<Long, Long> countChildren(List<Long> ids) {
        Map<Long, Long> map = new HashMap<>();
        if (ids.isEmpty()) {
            return map;
        }
        for (Map<String, Object> row : goodsMapper.countChildrenByParents(ids)) {
            map.put(toLong(v(row, "parentId")), toLong(v(row, "cnt")));
        }
        return map;
    }

    private Goods requireGoods(Long id) {
        Goods g = goodsMapper.selectById(id);
        if (g == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "物料不存在");
        }
        return g;
    }

    private boolean isTrue(Integer value) {
        return value != null && value == 1;
    }

    private int toInt(Boolean value) {
        return Boolean.TRUE.equals(value) ? 1 : 0;
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private List<String> splitText(String text) {
        if (!StringUtils.hasText(text)) {
            return new ArrayList<>();
        }
        return Arrays.stream(text.split(",")).filter(StringUtils::hasText).collect(Collectors.toList());
    }

    private Object v(Map<String, Object> map, String key) {
        if (map.containsKey(key)) {
            return map.get(key);
        }
        for (Map.Entry<String, Object> e : map.entrySet()) {
            if (e.getKey().equalsIgnoreCase(key)) {
                return e.getValue();
            }
        }
        return null;
    }

    private String str(Object value) {
        return value == null ? null : value.toString();
    }

    private long toLong(Object value) {
        if (value == null) {
            return 0L;
        }
        return value instanceof Number n ? n.longValue() : Long.parseLong(value.toString());
    }

    private Integer toInt(Object value) {
        if (value == null) {
            return null;
        }
        return value instanceof Number n ? n.intValue() : Integer.parseInt(value.toString());
    }

    private BigDecimal toDecimal(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof BigDecimal b) {
            return b;
        }
        return new BigDecimal(value.toString());
    }
}
