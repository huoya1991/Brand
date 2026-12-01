package com.lxj.brandcollateral.shop.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class CartAddRequest {

    @NotNull(message = "物料不能为空")
    private Long goodsId;

    private BigDecimal qty;
    private Integer width;
    private Integer height;

    private String customText;

    private String remark;

    private String fileKey;
}
