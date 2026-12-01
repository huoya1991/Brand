package com.lxj.brandcollateral.store.dto;

import lombok.Data;

/**
 * 门店列表查询条件，page/size 由前端传入并按上限截断。
 */
@Data
public class StoreQuery {
    private Integer page = 1;
    private Integer size = 10;
    private String keyword;
    private String storeStatus;
    private String storeMode;
    private String franchiseType;
    private String team;
    private Long supplierId;
}
