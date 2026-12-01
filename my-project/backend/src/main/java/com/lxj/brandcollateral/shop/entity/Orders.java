package com.lxj.brandcollateral.shop.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 订单（购物车生成）。状态见订单状态字典，默认待接单。
 */
@Data
@TableName("orders")
public class Orders {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String orderNo;
    private String orderName;
    private String storeNo;
    private Long ordererId;
    private String reqStoreNo;
    private String reqName;
    private LocalDate arriveDate;
    private String projectType;
    private String projectName;
    private String orderKind;
    private Integer needInstall;
    private Long supplierId;
    private String status;
    private String orderStage;
    private BigDecimal materialFee;
    private BigDecimal shipFee;
    private BigDecimal totalFee;
    private String remark;
    private String idempotencyKey;
    private Integer version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Long createdBy;
    private Long updatedBy;

    @TableLogic
    private Integer deleted;
}
