package com.lxj.brandcollateral.rating.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 供应商已完结订单行（用于评价明细）。
 */
public record EvaluableOrderRow(
        Long orderId,
        String orderNo,
        String orderName,
        String storeNo,
        String storeName,
        BigDecimal totalFee,
        LocalDateTime completedAt,
        long evalCount,
        boolean myEvaluated) {
}
