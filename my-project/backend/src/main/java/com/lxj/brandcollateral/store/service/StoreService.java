package com.lxj.brandcollateral.store.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lxj.brandcollateral.common.api.ErrorCode;
import com.lxj.brandcollateral.common.api.PageResult;
import com.lxj.brandcollateral.common.exception.BizException;
import com.lxj.brandcollateral.common.file.FileStorageService;
import com.lxj.brandcollateral.security.LoginUser;
import com.lxj.brandcollateral.store.dto.Dimension;
import com.lxj.brandcollateral.store.dto.GoodsRef;
import com.lxj.brandcollateral.store.dto.PointImageView;
import com.lxj.brandcollateral.store.dto.SpecialSizeRequest;
import com.lxj.brandcollateral.store.dto.StoreDetail;
import com.lxj.brandcollateral.store.dto.StoreInfoRequest;
import com.lxj.brandcollateral.store.dto.StoreOptions;
import com.lxj.brandcollateral.store.dto.StoreQuery;
import com.lxj.brandcollateral.store.dto.StoreRow;
import com.lxj.brandcollateral.store.dto.StoreSaveRequest;
import com.lxj.brandcollateral.store.dto.SupplierOption;
import com.lxj.brandcollateral.store.dto.TagFlatRow;
import com.lxj.brandcollateral.store.dto.TagGroup;
import com.lxj.brandcollateral.store.dto.TagValue;
import com.lxj.brandcollateral.store.entity.Store;
import com.lxj.brandcollateral.store.entity.StoreGoodsRel;
import com.lxj.brandcollateral.store.entity.StorePointImage;
import com.lxj.brandcollateral.store.entity.StoreSpecialSize;
import com.lxj.brandcollateral.store.entity.StoreTag;
import com.lxj.brandcollateral.store.mapper.StoreGoodsRelMapper;
import com.lxj.brandcollateral.store.mapper.StoreMapper;
import com.lxj.brandcollateral.store.mapper.StorePointImageMapper;
import com.lxj.brandcollateral.store.mapper.StoreSpecialSizeMapper;
import com.lxj.brandcollateral.store.mapper.StoreTagMapper;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class StoreService {

    private static final int MAX_PAGE_SIZE = 50;
    private static final long MAX_IMAGE_SIZE = 10L * 1024 * 1024;
    private static final Set<String> IMAGE_TYPES = Set.of("image/jpeg", "image/png");

    private final StoreMapper storeMapper;
    private final StoreTagMapper tagMapper;
    private final StoreSpecialSizeMapper sizeMapper;
    private final StoreGoodsRelMapper goodsRelMapper;
    private final StorePointImageMapper pointImageMapper;
    private final FileStorageService fileStorageService;

    public StoreService(StoreMapper storeMapper, StoreTagMapper tagMapper,
                        StoreSpecialSizeMapper sizeMapper, StoreGoodsRelMapper goodsRelMapper,
                        StorePointImageMapper pointImageMapper, FileStorageService fileStorageService) {
        this.storeMapper = storeMapper;
        this.tagMapper = tagMapper;
        this.sizeMapper = sizeMapper;
        this.goodsRelMapper = goodsRelMapper;
        this.pointImageMapper = pointImageMapper;
        this.fileStorageService = fileStorageService;
    }

    public PageResult<StoreRow> page(StoreQuery query, LoginUser user) {
        int pageNo = query.getPage() == null || query.getPage() < 1 ? 1 : query.getPage();
        int size = query.getSize() == null || query.getSize() < 1 ? 10 : Math.min(query.getSize(), MAX_PAGE_SIZE);

        LambdaQueryWrapper<Store> wrapper = Wrappers.lambdaQuery();
        if (StringUtils.hasText(query.getKeyword())) {
            String keyword = query.getKeyword().trim();
            wrapper.and(w -> w.like(Store::getStoreNo, keyword).or().like(Store::getStoreName, keyword));
        }
        wrapper.eq(StringUtils.hasText(query.getStoreStatus()), Store::getStoreStatus, query.getStoreStatus())
                .eq(StringUtils.hasText(query.getStoreMode()), Store::getStoreMode, query.getStoreMode())
                .eq(StringUtils.hasText(query.getFranchiseType()), Store::getFranchiseType, query.getFranchiseType())
                .eq(StringUtils.hasText(query.getTeam()), Store::getTeam, query.getTeam())
                .eq(query.getSupplierId() != null, Store::getSupplierId, query.getSupplierId());
        applyScope(wrapper, user);
        wrapper.orderByDesc(Store::getUpdatedAt).orderByDesc(Store::getId);

        Page<Store> result = storeMapper.selectPage(new Page<>(pageNo, size), wrapper);
        Map<Long, String> supplierNames = supplierNameMap();
        List<StoreRow> rows = result.getRecords().stream().map(store -> new StoreRow(
                store.getId(), store.getStoreNo(), store.getStoreName(), store.getProvince(), store.getCity(),
                store.getDistrict(), store.getStoreStatus(), store.getStoreMode(), store.getStoreType(),
                store.getFranchiseType(), store.getTeam(), store.getOpArea(), store.getOwnerName(),
                store.getOwnerPhone(), store.getEvaluatorName(), store.getEvaluatorPhone(), store.getAddress(),
                store.getSupplierId(), supplierNames.get(store.getSupplierId()),
                store.getOpenAt(), store.getUpdatedAt())).toList();
        return new PageResult<>(result.getTotal(), rows);
    }

    public StoreDetail detail(Long id, LoginUser user) {
        Store store = requireStore(id);
        checkAccess(store, user);
        List<Long> tagIds = tagMapper.selectList(Wrappers.<StoreTag>lambdaQuery()
                        .eq(StoreTag::getStoreNo, store.getStoreNo()))
                .stream().map(StoreTag::getTagId).toList();
        List<GoodsRef> goods = storeMapper.selectGoodsByStoreNo(store.getStoreNo());
        List<PointImageView> pointImages = pointImages(store.getStoreNo());
        return new StoreDetail(store.getId(), store.getStoreNo(), store.getStoreName(), store.getProvince(),
                store.getCity(), store.getDistrict(), store.getStoreStatus(), store.getStoreMode(),
                store.getStoreType(), store.getFranchiseType(), store.getTeam(), store.getOpArea(),
                store.getOwnerName(), store.getOwnerPhone(), store.getEvaluatorName(),
                store.getEvaluatorPhone(), store.getAddress(),
                store.getSupplierId(), supplierNameMap().get(store.getSupplierId()), store.getRenovationDays(),
                store.getEnterAt(), store.getHandoverAt(), store.getOpenAt(), store.getInfoMsg(),
                dimensionOf(store), store.getRemark(), store.getUpdatedAt(), tagIds, goods, pointImages);
    }

    @Transactional
    public Long create(StoreSaveRequest request, LoginUser user) {
        String storeNo = request.getStoreNo().trim();
        if (storeMapper.countByStoreNo(storeNo, -1L) > 0) {
            throw new BizException(ErrorCode.CONFLICT, "店铺编号已存在");
        }
        Store store = new Store();
        BeanUtils.copyProperties(request, store);
        store.setStoreNo(storeNo);
        store.setSource("manual");
        store.setCreatedBy(user.getId());
        store.setUpdatedBy(user.getId());
        storeMapper.insert(store);
        return store.getId();
    }

    @Transactional
    public void update(Long id, StoreSaveRequest request, LoginUser user) {
        Store store = requireStore(id);
        checkAccess(store, user);
        String storeNo = request.getStoreNo().trim();
        if (storeMapper.countByStoreNo(storeNo, id) > 0) {
            throw new BizException(ErrorCode.CONFLICT, "店铺编号已存在");
        }
        String oldStoreNo = store.getStoreNo();
        BeanUtils.copyProperties(request, store, "id", "source", "createdBy", "createdAt");
        store.setStoreNo(storeNo);
        store.setUpdatedBy(user.getId());
        storeMapper.updateById(store);

        if (!oldStoreNo.equals(storeNo)) {
            moveChildren(oldStoreNo, storeNo);
        }
    }

    @Transactional
    public void saveTags(Long id, List<Long> tagIds, LoginUser user) {
        Store store = requireStore(id);
        checkAccess(store, user);
        List<Long> ids = cleanIds(tagIds);
        if (!ids.isEmpty() && storeMapper.countValidTags(ids) != ids.size()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "存在无效的门店标签");
        }
        tagMapper.delete(Wrappers.<StoreTag>lambdaQuery().eq(StoreTag::getStoreNo, store.getStoreNo()));
        for (Long tagId : ids) {
            StoreTag relation = new StoreTag();
            relation.setStoreNo(store.getStoreNo());
            relation.setTagId(tagId);
            relation.setCreatedBy(user.getId());
            tagMapper.insert(relation);
        }
    }

    public void saveDimension(Long id, SpecialSizeRequest request, LoginUser user) {
        Store store = requireStore(id);
        checkAccess(store, user);
        store.setDimPrice(trimToNull(request.price()));
        store.setDimDoor(trimToNull(request.door()));
        store.setDimPoster(trimToNull(request.poster()));
        store.setDimNote(trimToNull(request.note()));
        storeMapper.updateById(store);
    }

    public void saveInfo(Long id, StoreInfoRequest request, LoginUser user) {
        if (request.supplierId() == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "负责供应商不能为空");
        }
        Store store = requireStore(id);
        checkAccess(store, user);
        store.setSupplierId(request.supplierId());
        store.setRenovationDays(request.renovationDays());
        store.setEnterAt(request.enterAt());
        store.setHandoverAt(request.handoverAt());
        store.setOpenAt(request.openAt());
        store.setInfoMsg(trimToNull(request.infoMsg()));
        storeMapper.updateById(store);
    }

    @Transactional
    public void saveGoods(Long id, List<Long> goodsIds, LoginUser user) {
        Store store = requireStore(id);
        checkAccess(store, user);
        List<Long> ids = cleanIds(goodsIds);
        if (!ids.isEmpty() && storeMapper.countValidGoods(ids) != ids.size()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "存在无效的关联商品");
        }
        goodsRelMapper.delete(Wrappers.<StoreGoodsRel>lambdaQuery()
                .eq(StoreGoodsRel::getStoreNo, store.getStoreNo()));
        for (Long goodsId : ids) {
            StoreGoodsRel relation = new StoreGoodsRel();
            relation.setStoreNo(store.getStoreNo());
            relation.setGoodsId(goodsId);
            relation.setSource("store");
            relation.setCreatedBy(user.getId());
            goodsRelMapper.insert(relation);
        }
    }

    public PointImageView uploadPointImage(Long id, MultipartFile file, LoginUser user) {
        Store store = requireStore(id);
        checkAccess(store, user);
        if (file == null || file.isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "请选择要上传的图片");
        }
        if (!IMAGE_TYPES.contains(file.getContentType())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "点位图仅支持 JPG / PNG 格式");
        }
        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new BizException(ErrorCode.BAD_REQUEST, "单张图片不能超过 10MB");
        }
        FileStorageService.StoredFile stored = fileStorageService.store(file, "store");
        StorePointImage image = new StorePointImage();
        image.setStoreNo(store.getStoreNo());
        image.setObjectKey(stored.objectKey());
        image.setFileName(stored.fileName());
        image.setFileSize(stored.fileSize());
        image.setMime(stored.mime());
        image.setCreatedBy(user.getId());
        pointImageMapper.insert(image);
        return toView(image);
    }

    @Transactional
    public void deletePointImage(Long id, Long imageId, LoginUser user) {
        Store store = requireStore(id);
        checkAccess(store, user);
        StorePointImage image = pointImageMapper.selectById(imageId);
        if (image == null || !store.getStoreNo().equals(image.getStoreNo())) {
            throw new BizException(ErrorCode.NOT_FOUND, "点位图不存在");
        }
        pointImageMapper.deleteById(imageId);
        fileStorageService.delete(image.getObjectKey());
    }

    @Transactional
    public void delete(Long id, LoginUser user) {
        Store store = requireStore(id);
        checkAccess(store, user);
        String storeNo = store.getStoreNo();
        tagMapper.delete(Wrappers.<StoreTag>lambdaQuery().eq(StoreTag::getStoreNo, storeNo));
        sizeMapper.delete(Wrappers.<StoreSpecialSize>lambdaQuery().eq(StoreSpecialSize::getStoreNo, storeNo));
        goodsRelMapper.delete(Wrappers.<StoreGoodsRel>lambdaQuery().eq(StoreGoodsRel::getStoreNo, storeNo));
        for (StorePointImage image : pointImageMapper.selectList(Wrappers.<StorePointImage>lambdaQuery()
                .eq(StorePointImage::getStoreNo, storeNo))) {
            fileStorageService.delete(image.getObjectKey());
            pointImageMapper.deleteById(image.getId());
        }
        storeMapper.deleteById(id);
    }

    public StoreOptions options(LoginUser user, String keyword) {
        List<SupplierOption> suppliers = storeMapper.selectSupplierOptions();
        if ("supplier".equals(user.getRoleCode()) || "factory".equals(user.getRoleCode())) {
            suppliers = suppliers.stream()
                    .filter(item -> Objects.equals(item.id(), user.getSupplierId()))
                    .toList();
        }
        return new StoreOptions(suppliers, tagGroups(), storeMapper.selectGoodsOptions(
                keyword == null ? "" : keyword.trim()));
    }

    public List<GoodsRef> goodsOptions(String keyword) {
        return storeMapper.selectGoodsOptions(keyword == null ? "" : keyword.trim());
    }

    private List<PointImageView> pointImages(String storeNo) {
        return pointImageMapper.selectList(Wrappers.<StorePointImage>lambdaQuery()
                        .eq(StorePointImage::getStoreNo, storeNo)
                        .orderByAsc(StorePointImage::getId))
                .stream().map(this::toView).toList();
    }

    private PointImageView toView(StorePointImage image) {
        return new PointImageView(image.getId(), image.getObjectKey(), "/uploads/" + image.getObjectKey(),
                image.getFileName(), image.getFileSize() == null ? 0L : image.getFileSize());
    }

    /**
     * 旧版按行维护的特殊尺寸，仅在新字段均为空时兜底展示。
     */
    private Dimension dimensionOf(Store store) {
        if (StringUtils.hasText(store.getDimPrice()) || StringUtils.hasText(store.getDimDoor())
                || StringUtils.hasText(store.getDimPoster()) || StringUtils.hasText(store.getDimNote())) {
            return new Dimension(store.getDimPrice(), store.getDimDoor(), store.getDimPoster(), store.getDimNote());
        }
        List<StoreSpecialSize> legacy = sizeMapper.selectList(Wrappers.<StoreSpecialSize>lambdaQuery()
                .eq(StoreSpecialSize::getStoreNo, store.getStoreNo()));
        if (legacy.isEmpty()) {
            return new Dimension(null, null, null, null);
        }
        String price = null;
        String door = null;
        String poster = null;
        String note = null;
        for (StoreSpecialSize item : legacy) {
            String name = item.getSizeName() == null ? "" : item.getSizeName();
            String size = sizeText(item);
            if (name.contains("价格牌")) {
                price = size;
            } else if (name.contains("门贴")) {
                door = size;
            } else if (name.contains("海报")) {
                poster = size;
            }
            if (note == null && StringUtils.hasText(item.getRemark())) {
                note = item.getRemark();
            }
        }
        return new Dimension(price, door, poster, note);
    }

    private String sizeText(StoreSpecialSize item) {
        if (item.getWidthMm() != null && item.getHeightMm() != null) {
            return item.getWidthMm() + "×" + item.getHeightMm();
        }
        return null;
    }

    private void moveChildren(String oldStoreNo, String storeNo) {
        StoreTag tag = new StoreTag();
        tag.setStoreNo(storeNo);
        tagMapper.update(tag, Wrappers.<StoreTag>lambdaUpdate().eq(StoreTag::getStoreNo, oldStoreNo));

        StoreSpecialSize size = new StoreSpecialSize();
        size.setStoreNo(storeNo);
        sizeMapper.update(size, Wrappers.<StoreSpecialSize>lambdaUpdate().eq(StoreSpecialSize::getStoreNo, oldStoreNo));

        StoreGoodsRel goods = new StoreGoodsRel();
        goods.setStoreNo(storeNo);
        goodsRelMapper.update(goods, Wrappers.<StoreGoodsRel>lambdaUpdate().eq(StoreGoodsRel::getStoreNo, oldStoreNo));

        StorePointImage image = new StorePointImage();
        image.setStoreNo(storeNo);
        pointImageMapper.update(image, Wrappers.<StorePointImage>lambdaUpdate()
                .eq(StorePointImage::getStoreNo, oldStoreNo));
    }

    private List<TagGroup> tagGroups() {
        Map<Long, List<TagValue>> grouped = new LinkedHashMap<>();
        Map<Long, String> names = new LinkedHashMap<>();
        for (TagFlatRow row : storeMapper.selectTagFlat()) {
            names.putIfAbsent(row.getTypeId(), row.getTypeName());
            grouped.computeIfAbsent(row.getTypeId(), key -> new ArrayList<>())
                    .add(new TagValue(row.getTagId(), row.getTagName()));
        }
        return names.entrySet().stream()
                .map(entry -> new TagGroup(entry.getKey(), entry.getValue(), grouped.get(entry.getKey())))
                .toList();
    }

    private Map<Long, String> supplierNameMap() {
        return storeMapper.selectSupplierOptions().stream()
                .filter(item -> item.id() != null)
                .collect(Collectors.toMap(SupplierOption::id, SupplierOption::name, (a, b) -> a));
    }

    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }

    private List<Long> cleanIds(List<Long> ids) {
        if (ids == null) {
            return List.of();
        }
        return ids.stream().filter(Objects::nonNull).distinct().toList();
    }

    private Store requireStore(Long id) {
        Store store = storeMapper.selectById(id);
        if (store == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "门店不存在");
        }
        return store;
    }

    /**
     * 门店账号仅见本店，供应商/工厂仅见自己负责的门店，其余角色按授权范围全量可见。
     */
    private void applyScope(LambdaQueryWrapper<Store> wrapper, LoginUser user) {
        String role = user.getRoleCode();
        if ("store".equals(role)) {
            if (user.getStoreNo() == null) {
                wrapper.eq(Store::getId, -1L);
            } else {
                wrapper.eq(Store::getStoreNo, user.getStoreNo());
            }
        } else if ("supplier".equals(role) || "factory".equals(role)) {
            if (user.getSupplierId() == null) {
                wrapper.eq(Store::getId, -1L);
            } else {
                wrapper.eq(Store::getSupplierId, user.getSupplierId());
            }
        }
    }

    private void checkAccess(Store store, LoginUser user) {
        String role = user.getRoleCode();
        if ("store".equals(role) && !Objects.equals(store.getStoreNo(), user.getStoreNo())) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权访问该门店");
        }
        if (("supplier".equals(role) || "factory".equals(role))
                && !Objects.equals(store.getSupplierId(), user.getSupplierId())) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权访问该门店");
        }
    }
}
