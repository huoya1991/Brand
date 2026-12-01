package com.lxj.brandcollateral.dish.dto;

import lombok.Data;

@Data
public class DishQuery {
    private Integer page = 1;
    private Integer size = 10;
    private String keyword;
    private String storeNo;
}
