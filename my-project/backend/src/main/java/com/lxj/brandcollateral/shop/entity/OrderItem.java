package com.lxj.brandcollateral.shop.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单明细（保存物料快照，物料后续变更/删除不影响历史单据）。
 */
@Data
@TableName("order_item")
public class OrderItem {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private Long goodsId;
    private String goodsSnapshot;
    private BigDecimal qty;
    private BigDecimal unitPrice;
    private BigDecimal subtotal;
    private String customText;
    private String fileKey;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
