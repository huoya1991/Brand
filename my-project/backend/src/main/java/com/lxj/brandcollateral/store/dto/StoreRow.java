package com.lxj.brandcollateral.store.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record StoreRow(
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
        LocalDate openAt,
        LocalDateTime updatedAt) {
}
