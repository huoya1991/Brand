package com.lxj.brandcollateral.dish.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DishDetail(
        Long id,
        String storeNo,
        String storeName,
        String nameCn,
        String nameEn,
        BigDecimal price,
        String archiveKey,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
