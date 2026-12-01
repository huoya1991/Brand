package com.lxj.brandcollateral.supplier.dto;

import lombok.Data;

/**
 * 供应商列表查询条件，page/size 由前端传入并按上限截断。
 */
@Data
public class SupplierQuery {
    private Integer page = 1;
    private Integer size = 10;
    private String keyword;
    private String category;
    private String coopStatus;
    private Boolean enabled;
}
