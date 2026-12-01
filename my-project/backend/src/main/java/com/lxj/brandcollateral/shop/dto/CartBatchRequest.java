package com.lxj.brandcollateral.shop.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 批量加入购物车（子物料分项 / 推荐包整包）。
 */
@Data
public class CartBatchRequest {

    private List<Line> items;

    @Data
    public static class Line {
        private Long goodsId;
        private BigDecimal qty;
        private Integer width;
        private Integer height;
        private String customText;
        private String remark;
        private String fileKey;
    }
}
