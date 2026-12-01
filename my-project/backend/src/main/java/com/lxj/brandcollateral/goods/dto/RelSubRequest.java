package com.lxj.brandcollateral.goods.dto;

import lombok.Data;

import java.util.List;

@Data
public class RelSubRequest {
    private List<Long> childIds;
}
