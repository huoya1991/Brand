package com.lxj.brandcollateral.goods.dto;

import java.time.LocalDateTime;

/**
 * 物料数量统计：总数量、待审核、已上架、已下架 + 数据更新时间。
 */
public record GoodsStats(
        long total,
        long pending,
        long onShelf,
        long offShelf,
        LocalDateTime updatedAt) {
}
