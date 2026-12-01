package com.lxj.brandcollateral.shop.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * 我要报货目录：已上架物料（含子物料与定制文案配置）+ 已上架推荐包。
 */
public record ShopCatalog(List<ShopGoods> goods, List<ShopPackage> packages) {

    public record ShopGoods(
            Long id,
            String goodsNo,
            String goodsName,
            String goodsType,
            String mode,
            List<String> area,
            List<String> tags,
            BigDecimal price,
            String unit,
            String remark,
            List<String> ctexts,
            String imageUrl,
            boolean inCart,
            List<ShopChild> children,
            Integer widthMm,
            Integer heightMm,
            String widthOp,
            String heightOp) {
    }

    public record ShopChild(
            Long id,
            String goodsNo,
            String goodsName,
            String goodsType,
            BigDecimal price,
            String unit,
            List<String> ctexts,
            Integer widthMm,
            Integer heightMm,
            String widthOp,
            String heightOp) {
    }

    public record ShopPackage(
            Long id,
            String name,
            List<String> tags,
            int goodsCount,
            BigDecimal refPrice,
            List<ShopGoods> goods) {
    }
}
