package com.lxj.brandcollateral.order.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单详情：订单信息 + 项目信息 + 物料明细。
 */
public record OrderDetail(
        Long id,
        String orderNo,
        String orderName,
        String projectType,
        String projectName,
        String orderKind,
        String status,
        String orderStage,
        Integer needInstall,
        String storeNo,
        String storeName,
        String team,
        String opArea,
        String storeStatus,
        String franchiseType,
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
        String remark,
        int itemCount,
        BigDecimal totalQty,
        List<OrderItemView> items) {
}
