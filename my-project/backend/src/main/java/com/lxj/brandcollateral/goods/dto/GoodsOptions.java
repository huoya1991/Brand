package com.lxj.brandcollateral.goods.dto;

import java.util.List;

/**
 * 商品中心表单与关联弹窗所需的下拉数据。
 */
public record GoodsOptions(
        List<StoreOption> stores,
        List<String> tags,
        List<GoodsOption> goodsPool) {

    public record StoreOption(String storeNo, String storeName) {
    }

    public record GoodsOption(Long id, String label) {
    }
}
