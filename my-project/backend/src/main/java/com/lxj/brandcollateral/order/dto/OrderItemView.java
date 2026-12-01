package com.lxj.brandcollateral.order.dto;

import java.math.BigDecimal;

/**
 * 订单物料明细（取下单时的物料快照）。
 */
public record OrderItemView(
        Long goodsId,
        String goodsNo,
        String goodsName,
        Integer widthMm,
        Integer heightMm,
        String unit,
        BigDecimal price,
        BigDecimal qty,
        BigDecimal subtotal,
        String customText,
        String remark,
        String imageUrl,
        String fileUrl) {
}
