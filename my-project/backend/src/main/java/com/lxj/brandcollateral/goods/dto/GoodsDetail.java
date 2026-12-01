package com.lxj.brandcollateral.goods.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record GoodsDetail(
        Long id,
        String goodsNo,
        String goodsName,
        String mode,
        String area,
        String tags,
        String goodsType,
        String material,
        String craft,
        String factoryMaterial,
        String factoryCraft,
        Integer widthMm,
        String widthOp,
        Integer heightMm,
        String heightOp,
        Integer weightG,
        BigDecimal price,
        String unit,
        boolean needInstall,
        Integer arriveExtendDays,
        BigDecimal minQty,
        boolean superMember,
        BigDecimal discountRate,
        String specialColor,
        String productParams,
        String checkCode,
        List<String> ctexts,
        boolean needUpload,
        String remark,
        String belong,
        String auditStatus,
        boolean rejected,
        String rejectNote,
        String shelfStatus,
        Long supplierId,
        List<String> storeNos,
        List<GoodsImageRow> images,
        List<GoodsChildView> children,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
