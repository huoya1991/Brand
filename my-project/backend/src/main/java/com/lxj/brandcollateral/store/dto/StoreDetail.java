package com.lxj.brandcollateral.store.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record StoreDetail(
        Long id,
        String storeNo,
        String storeName,
        String province,
        String city,
        String district,
        String storeStatus,
        String storeMode,
        String storeType,
        String franchiseType,
        String team,
        String opArea,
        String ownerName,
        String ownerPhone,
        String evaluatorName,
        String evaluatorPhone,
        String address,
        Long supplierId,
        String supplierName,
        Integer renovationDays,
        LocalDate enterAt,
        LocalDate handoverAt,
        LocalDate openAt,
        String infoMsg,
        Dimension dimension,
        String remark,
        LocalDateTime updatedAt,
        List<Long> tagIds,
        List<GoodsRef> goods,
        List<PointImageView> pointImages) {
}
