package com.lxj.brandcollateral.goods.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 物料（商品中心）。audit_status: unaudited/audited；shelf_status: offshelf/onshelf。
 */
@Data
@TableName("goods")
public class Goods {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String goodsNo;
    private String goodsName;
    private String mode;
    private String area;

    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String tags;

    private String material;
    private String craft;
    private String factoryMaterial;
    private String factoryCraft;
    private String goodsType;
    private Integer widthMm;
    private String widthOp;
    private Integer heightMm;
    private String heightOp;
    private Integer weightG;
    private BigDecimal price;
    private String unit;
    private Integer needInstall;
    private Integer arriveExtendDays;
    private BigDecimal minQty;
    private Integer superMember;
    private BigDecimal discountRate;

    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String specialColor;

    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String productParams;

    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String checkCode;

    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String customText;

    private Integer needUpload;

    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String remark;

    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String belong;

    private String auditStatus;
    private Long auditBy;
    private LocalDateTime auditAt;
    private Integer rejected;

    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String rejectNote;

    private String shelfStatus;
    private Long supplierId;
    private Integer version;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Long createdBy;
    private Long updatedBy;

    @TableLogic
    private Integer deleted;
}
