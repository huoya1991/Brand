package com.lxj.brandcollateral.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 门店签收驳回：必须填写驳回原因。
 */
public record OrderRejectRequest(
        @NotBlank(message = "请填写驳回原因")
        @Size(max = 255, message = "驳回原因不能超过 255 个字符") String reason) {
}
