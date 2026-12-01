package com.lxj.brandcollateral.rating.dto;

import lombok.Data;

@Data
public class RatingQuery {
    private Integer page = 1;
    private Integer size = 10;
    private String keyword;
}
