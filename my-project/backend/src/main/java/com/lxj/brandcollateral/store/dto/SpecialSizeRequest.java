package com.lxj.brandcollateral.store.dto;

import jakarta.validation.constraints.Size;

public record SpecialSizeRequest(
        @Size(max = 64, message = "价格牌尺寸不能超过 64 个字符") String price,
        @Size(max = 64, message = "门贴尺寸不能超过 64 个字符") String door,
        @Size(max = 64, message = "海报尺寸不能超过 64 个字符") String poster,
        @Size(max = 500, message = "其他特殊备注不能超过 500 个字符") String note) {
}
