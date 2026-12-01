package com.lxj.brandcollateral.pkg.dto;

import java.math.BigDecimal;

/**
 * 推荐包可选商品。parentId/parentName 仅子物料有值，用于选择弹窗按主商品分组展示。
 */
public record PackageGoodsView(
        Long id,
        String goodsNo,
        String goodsName,
        String goodsType,
        String mode,
        String material,
        Integer widthMm,
        Integer heightMm,
        BigDecimal price,
        String unit,
        Long parentId,
        String parentName) {
}
