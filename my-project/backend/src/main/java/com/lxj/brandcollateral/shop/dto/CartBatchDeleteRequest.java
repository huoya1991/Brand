package com.lxj.brandcollateral.shop.dto;

import lombok.Data;

import java.util.List;

@Data
public class CartBatchDeleteRequest {

    private List<Long> goodsIds;
}
