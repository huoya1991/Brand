package com.lxj.brandcollateral.goods.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record GoodsRow(
        Long id,
        String goodsNo,
        String goodsName,
        String mode,
        String area,
        String tags,
        String goodsType,
        String material,
        Integer widthMm,
        Integer heightMm,
        BigDecimal price,
        String unit,
        String remark,
        String auditStatus,
        String shelfStatus,
        boolean rejected,
        String rejectNote,
        long childCount,
        String firstImageUrl,
        LocalDateTime updatedAt) {
}
