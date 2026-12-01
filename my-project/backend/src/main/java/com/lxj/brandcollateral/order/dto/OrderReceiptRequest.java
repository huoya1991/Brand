package com.lxj.brandcollateral.order.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 上传签收单：先通过上传接口拿到对象键，再提交到订单。
 */
public record OrderReceiptRequest(
        @NotBlank(message = "请上传签收单文件") String fileKey,
        String fileName) {
}
