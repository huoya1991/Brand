package com.lxj.brandcollateral.goods.dto;

import lombok.Data;

@Data
public class GoodsQuery {
    private Integer page = 1;
    private Integer size = 10;
    private String keyword;
    private String mode;
    private String goodsType;
    private String auditStatus;
    private String shelfStatus;
}
