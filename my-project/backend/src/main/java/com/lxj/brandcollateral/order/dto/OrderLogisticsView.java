package com.lxj.brandcollateral.order.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 物流单 + 轨迹（订单中心「查看物流」）。
 */
public record OrderLogisticsView(
        Long id,
        String shipMode,
        String expressCompany,
        String trackingNo,
        LocalDateTime pickupTime,
        String status,
        String remark,
        LocalDateTime createdAt,
        List<OrderTraceView> traces) {
}
