package com.lxj.brandcollateral.rating.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class RatingSubmitRequest {

    @NotNull(message = "订单不能为空")
    private Long orderId;

    @NotNull(message = "总体评分不能为空")
    @DecimalMin(value = "1", message = "总体评分范围为 1~5")
    @DecimalMax(value = "5", message = "总体评分范围为 1~5")
    private BigDecimal overallScore;

    @DecimalMin(value = "1", message = "交付及时性评分范围为 1~5")
    @DecimalMax(value = "5", message = "交付及时性评分范围为 1~5")
    private BigDecimal deliveryScore;

    @DecimalMin(value = "1", message = "物料质量评分范围为 1~5")
    @DecimalMax(value = "5", message = "物料质量评分范围为 1~5")
    private BigDecimal qualityScore;

    @NotBlank(message = "评价内容不能为空")
    @Size(max = 1000, message = "评价内容不能超过 1000 个字符")
    private String content;
}
