package com.lxj.brandcollateral.pkg.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lxj.brandcollateral.common.api.ErrorCode;
import com.lxj.brandcollateral.common.exception.BizException;
import com.lxj.brandcollateral.pkg.dto.PackageDetail;
import com.lxj.brandcollateral.pkg.dto.PackageGoodsView;
import com.lxj.brandcollateral.pkg.dto.PackageRow;
import com.lxj.brandcollateral.pkg.dto.PackageSaveRequest;
import com.lxj.brandcollateral.pkg.entity.PackageEntity;
import com.lxj.brandcollateral.pkg.entity.PackageGoods;
import com.lxj.brandcollateral.pkg.mapper.PackageGoodsMapper;
import com.lxj.brandcollateral.pkg.mapper.PackageMapper;
import com.lxj.brandcollateral.security.LoginUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class PackageService {

    private final PackageMapper packageMapper;
    private final PackageGoodsMapper packageGoodsMapper;
    private final ObjectMapper objectMapper;

    public PackageService(PackageMapper packageMapper, PackageGoodsMapper packageGoodsMapper,
                          ObjectMapper objectMapper) {
        this.packageMapper = packageMapper;
        this.packageGoodsMapper = packageGoodsMapper;
        this.objectMapper = objectMapper;
    }

    public List<PackageRow> list() {
        List<Map<String, Object>> rows = packageMapper.selectPackages();
        if (rows.isEmpty()) {
            return List.of();
        }
        List<Long> ids = rows.stream().map(m -> toLong(v(m, "id"))).toList();
        Map<Long, Long> counts = new HashMap<>();
        for (Map<String, Object> c : packageGoodsMapper.countByPackages(ids)) {
            counts.put(toLong(v(c, "packageId")), toLong(v(c, "cnt")));
        }
        List<PackageRow> result = new ArrayList<>();
        for (Map<String, Object> m : rows) {
            Long id = toLong(v(m, "id"));
            result.add(new PackageRow(id, str(v(m, "packageName")), split(str(v(m, "tags"))),
                    readList(str(v(m, "teamCodes"))), readList(str(v(m, "storeModes"))),
                    counts.getOrDefault(id, 0L), str(v(m, "status")),
                    str(v(m, "creatorName")), toDateTime(v(m, "createdAt"))));
        }
        return result;
    }

    public PackageDetail detail(Long id) {
        requirePackage(id);
        Map<String, Object> m = packageMapper.selectPackageById(id);
        return new PackageDetail(id, str(v(m, "packageName")), split(str(v(m, "tags"))),
                readList(str(v(m, "teamCodes"))), readList(str(v(m, "storeModes"))), str(v(m, "status")),
                str(v(m, "creatorName")), toDateTime(v(m, "createdAt")), goodsOf(id));
    }

    public List<PackageGoodsView> pool() {
        return packageMapper.selectGoodsPool().stream().map(this::toGoodsView).toList();
    }

    @Transactional
    public Long create(PackageSaveRequest request, LoginUser user) {
        String name = request.getName().trim();
        ensureNameUnique(name, null);
        List<Long> goodsIds = validGoods(request.getGoodsIds());
        PackageEntity p = new PackageEntity();
        applyBase(p, request);
        p.setStatus("offshelf");
        p.setCreatorId(user.getId());
        p.setCreatedBy(user.getId());
        p.setUpdatedBy(user.getId());
        packageMapper.insert(p);
        saveGoods(p.getId(), goodsIds);
        return p.getId();
    }

    @Transactional
    public void update(Long id, PackageSaveRequest request) {
        PackageEntity p = requirePackage(id);
        ensureNameUnique(request.getName().trim(), id);
        List<Long> goodsIds = validGoods(request.getGoodsIds());
        applyBase(p, request);
        packageMapper.updateById(p);
        saveGoods(id, goodsIds);
    }

    public void shelf(Long id, boolean on) {
        PackageEntity p = requirePackage(id);
        p.setStatus(on ? "onshelf" : "offshelf");
        packageMapper.updateById(p);
    }

    @Transactional
    public void delete(Long id) {
        requirePackage(id);
        packageGoodsMapper.delete(Wrappers.<PackageGoods>lambdaQuery()
                .eq(PackageGoods::getPackageId, id));
        packageMapper.deleteById(id);
    }

    private List<PackageGoodsView> goodsOf(Long packageId) {
        return packageMapper.selectPackageGoods(packageId).stream().map(this::toGoodsView).toList();
    }

    private PackageGoodsView toGoodsView(Map<String, Object> m) {
        return new PackageGoodsView(toLong(v(m, "id")), str(v(m, "goodsNo")), str(v(m, "goodsName")),
                str(v(m, "goodsType")), str(v(m, "mode")), str(v(m, "material")),
                toInt(v(m, "widthMm")), toInt(v(m, "heightMm")), toDecimal(v(m, "price")), str(v(m, "unit")),
                toNullableLong(v(m, "parentId")), str(v(m, "parentName")));
    }

    private void ensureNameUnique(String name, Long excludeId) {
        Long exists = packageMapper.selectCount(Wrappers.<PackageEntity>lambdaQuery()
                .eq(PackageEntity::getPackageName, name)
                .ne(excludeId != null, PackageEntity::getId, excludeId));
        if (exists != null && exists > 0) {
            throw new BizException(ErrorCode.BAD_REQUEST, "已存在同名推荐包，请换一个名称");
        }
    }

    private void applyBase(PackageEntity p, PackageSaveRequest request) {
        p.setPackageName(request.getName().trim());
        p.setTags(request.getTags() == null || request.getTags().isEmpty()
                ? null : String.join(",", request.getTags()));
        p.setTeamCodes(writeList(request.getTeamCodes()));
        p.setStoreModes(writeList(request.getStoreModes()));
    }

    private List<Long> validGoods(List<Long> goodsIds) {
        List<Long> clean = goodsIds == null ? List.of()
                : goodsIds.stream().filter(java.util.Objects::nonNull).distinct().toList();
        if (clean.isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "请至少选择一个商品");
        }
        return clean;
    }

    private void saveGoods(Long packageId, List<Long> goodsIds) {
        packageGoodsMapper.delete(Wrappers.<PackageGoods>lambdaQuery()
                .eq(PackageGoods::getPackageId, packageId));
        int sort = 0;
        for (Long goodsId : goodsIds) {
            PackageGoods rel = new PackageGoods();
            rel.setPackageId(packageId);
            rel.setGoodsId(goodsId);
            rel.setSort(sort++);
            packageGoodsMapper.insert(rel);
        }
    }

    private PackageEntity requirePackage(Long id) {
        PackageEntity p = packageMapper.selectById(id);
        if (p == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "推荐包不存在");
        }
        return p;
    }

    private List<String> readList(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {
            });
        } catch (Exception e) {
            return List.of();
        }
    }

    private String writeList(List<String> list) {
        try {
            return objectMapper.writeValueAsString(list == null ? List.of() : list);
        } catch (Exception e) {
            return "[]";
        }
    }

    private List<String> split(String text) {
        if (!StringUtils.hasText(text)) {
            return List.of();
        }
        return java.util.Arrays.stream(text.split("[,，]"))
                .map(String::trim).filter(StringUtils::hasText).collect(Collectors.toList());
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

    private Long toNullableLong(Object value) {
        return value == null ? null : toLong(value);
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

    private LocalDateTime toDateTime(Object value) {
        if (value instanceof LocalDateTime dt) {
            return dt;
        }
        return null;
    }
}
