package com.lxj.brandcollateral.shop.dto;

import java.math.BigDecimal;

/**
 * 购物车清单行（含物料展示信息与物料文件）。
 */
public record CartItemRow(
        Long goodsId,
        String goodsNo,
        String goodsName,
        String mode,
        String goodsType,
        Integer widthMm,
        Integer heightMm,
        BigDecimal price,
        String unit,
        BigDecimal qty,
        String customText,
        String fileKey,
        String fileUrl,
        String imageUrl) {
}
