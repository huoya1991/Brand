package com.lxj.brandcollateral.supplier.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record SupplierRow(
        Long id,
        String supplierNo,
        String fullName,
        String shortName,
        String category,
        String contactName,
        String contactPhone,
        String coopStatus,
        LocalDate coopStart,
        LocalDate coopEnd,
        boolean enabled,
        BigDecimal score,
        String grade,
        String address,
        LocalDateTime updatedAt) {
}
