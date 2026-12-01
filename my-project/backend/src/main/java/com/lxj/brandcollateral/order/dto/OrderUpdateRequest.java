package com.lxj.brandcollateral.order.dto;

import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * 接单前订单编辑内容（下单人可修改需求人、要求到店时间与备注）。
 */
public record OrderUpdateRequest(
        @Size(max = 64, message = "需求人不能超过 64 个字符") String reqName,
        LocalDate arriveDate,
        @Size(max = 500, message = "备注不能超过 500 个字符") String remark) {
}
