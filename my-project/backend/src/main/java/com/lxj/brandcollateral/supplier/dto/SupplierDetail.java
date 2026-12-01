package com.lxj.brandcollateral.supplier.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record SupplierDetail(
        Long id,
        String supplierNo,
        String fullName,
        String shortName,
        String category,
        String contactName,
        String contactPhone,
        String address,
        String coopStatus,
        LocalDate coopStart,
        LocalDate coopEnd,
        boolean enabled,
        BigDecimal score,
        String grade,
        String licenseKey,
        String remark,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
