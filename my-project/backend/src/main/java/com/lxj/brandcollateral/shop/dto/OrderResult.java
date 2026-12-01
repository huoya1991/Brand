package com.lxj.brandcollateral.shop.dto;

import java.math.BigDecimal;

public record OrderResult(
        Long orderId,
        String orderNo,
        String orderName,
        BigDecimal materialFee,
        BigDecimal shipFee,
        BigDecimal totalFee,
        int qty) {
}
