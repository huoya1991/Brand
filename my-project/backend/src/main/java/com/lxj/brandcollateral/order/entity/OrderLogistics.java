package com.lxj.brandcollateral.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 物流单：自配送或快递发货记录，售后补发会追加新单。
 */
@Data
@TableName("order_logistics")
public class OrderLogistics {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private String shipMode;
    private String expressCompany;
    private String trackingNo;
    private LocalDateTime pickupTime;
    private String mergeGroup;
    private String status;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Long createdBy;
}
