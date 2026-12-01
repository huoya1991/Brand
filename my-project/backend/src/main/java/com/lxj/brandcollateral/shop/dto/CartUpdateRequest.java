package com.lxj.brandcollateral.shop.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class CartUpdateRequest {

    private BigDecimal qty;
    private String customText;
}
