package com.lxj.brandcollateral.store.dto;

/**
 * 门店特殊尺寸（价格牌 / 门贴 / 海报）与其他备注。
 */
public record Dimension(String price, String door, String poster, String note) {
}
