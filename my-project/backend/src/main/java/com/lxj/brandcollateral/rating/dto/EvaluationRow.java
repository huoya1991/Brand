package com.lxj.brandcollateral.rating.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 单条评价明细（含评价人、评分、内容与供应商回复）。
 */
public record EvaluationRow(
        Long id,
        Long supplierId,
        Long evaluatorId,
        String evaluatorName,
        String evaluatorRole,
        BigDecimal overallScore,
        BigDecimal deliveryScore,
        BigDecimal qualityScore,
        String content,
        int modifyCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        String replyContent,
        LocalDateTime replyAt) {
}
