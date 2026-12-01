package com.lxj.brandcollateral.rating.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 供应商评价排行榜行：综合评分、等级、评价数与最近评价时间。
 */
public record LeaderboardRow(
        Long supplierId,
        String supplierNo,
        String supplierName,
        String fullName,
        BigDecimal score,
        String grade,
        long evalCount,
        LocalDateTime lastEvaluatedAt) {
}
