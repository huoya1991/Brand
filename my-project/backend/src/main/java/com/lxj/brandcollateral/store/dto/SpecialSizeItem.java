package com.lxj.brandcollateral.store.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SpecialSizeItem(
        @NotBlank(message = "尺寸名称不能为空") @Size(max = 64) String sizeName,
        Integer widthMm,
        Integer heightMm,
        @Size(max = 255) String remark) {
}
