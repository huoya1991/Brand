package com.lxj.brandcollateral.goods.dto;

import java.math.BigDecimal;

public record GoodsChildView(
        Long id,
        String goodsNo,
        String goodsName,
        String goodsType,
        String material,
        Integer widthMm,
        Integer heightMm,
        BigDecimal price,
        String unit,
        String auditStatus,
        String shelfStatus) {
}
