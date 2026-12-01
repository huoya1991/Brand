package com.lxj.brandcollateral.shop.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 购物车明细。
 */
@Data
@TableName("cart_item")
public class CartItem {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long cartId;
    private Long goodsId;
    private BigDecimal qty;
    private Integer widthMm;
    private Integer heightMm;
    private BigDecimal unitPrice;
    private String customText;
    private String remark;
    private String fileKey;
    private String goodsSnapshot;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
