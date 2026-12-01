package com.lxj.brandcollateral.order.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 订单中心列表行：门店信息 / 项目名称 / 订单状态 / 下单人 / 到店时间 / 费用 / 需求人。
 */
public record OrderRow(
        Long id,
        String orderNo,
        String orderName,
        String projectType,
        String orderKind,
        String status,
        String storeNo,
        String storeName,
        String team,
        String opArea,
        String storeStatus,
        String franchiseType,
        Long supplierId,
        String supplierName,
        String ordererName,
        LocalDateTime createdAt,
        LocalDate arriveDate,
        BigDecimal materialFee,
        BigDecimal shipFee,
        BigDecimal totalFee,
        String reqStoreNo,
        String reqStoreName,
        String reqName,
        int itemCount,
        BigDecimal totalQty) {
}
