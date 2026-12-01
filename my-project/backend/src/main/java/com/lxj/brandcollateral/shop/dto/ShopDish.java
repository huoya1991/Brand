package com.lxj.brandcollateral.shop.dto;

import java.math.BigDecimal;

/**
 * 报货时可选取的菜品（来自菜品管理）。
 */
public record ShopDish(
        Long id,
        String storeNo,
        String storeName,
        String nameCn,
        String nameEn,
        BigDecimal price) {
}
