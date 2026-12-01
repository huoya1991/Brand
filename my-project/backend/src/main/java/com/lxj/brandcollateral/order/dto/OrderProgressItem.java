package com.lxj.brandcollateral.order.dto;

import java.time.LocalDateTime;

/**
 * 订单进度节点（订单状态流水）。
 */
public record OrderProgressItem(
        String fromStatus,
        String toStatus,
        String action,
        String operatorName,
        String remark,
        LocalDateTime createdAt) {
}
