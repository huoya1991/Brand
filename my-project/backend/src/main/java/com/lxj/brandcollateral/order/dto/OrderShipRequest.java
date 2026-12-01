package com.lxj.brandcollateral.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * 发货登记：自配送或快递配送。
 */
public record OrderShipRequest(
        @NotBlank(message = "请选择配送方式")
        @Pattern(regexp = "self|express", message = "配送方式仅支持自配送或快递配送")
        String shipMode,
        @Size(max = 64, message = "快递公司不能超过 64 个字符") String expressCompany,
        @Size(max = 64, message = "运单号不能超过 64 个字符") String trackingNo,
        LocalDateTime pickupTime,
        @Size(max = 255, message = "物流备注不能超过 255 个字符") String remark) {
}
