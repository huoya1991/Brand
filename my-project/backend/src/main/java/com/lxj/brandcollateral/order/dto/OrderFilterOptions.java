package com.lxj.brandcollateral.order.dto;

import com.lxj.brandcollateral.store.dto.SupplierOption;

import java.util.List;

/**
 * 订单中心筛选下拉数据：战队取自门店数据，供应商取自供应商管理。
 */
public record OrderFilterOptions(
        List<String> teams,
        List<SupplierOption> suppliers) {
}
