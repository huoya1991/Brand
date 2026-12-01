package com.lxj.brandcollateral.shop.dto;

import java.util.List;

/**
 * 购物车需求信息下拉数据：门店报货固定当前门店，市场部报货可选择管辖门店。
 */
public record CartRequisition(boolean fixed, List<StoreOption> stores, String owner) {

    public record StoreOption(String storeNo, String storeName, String ownerName) {
    }
}
