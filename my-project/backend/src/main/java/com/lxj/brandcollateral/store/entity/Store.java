package com.lxj.brandcollateral.store.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("store")
public class Store {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String storeNo;
    private String storeName;

    // 以下可选字段允许被清空，更新时显式置 null
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String province;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String city;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String district;

    private String storeStatus;
    private String storeMode;

    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String storeType;
    /** 门店类型：DIRECT 直营 / FRANCHISE 加盟 */
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String franchiseType;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String team;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String opArea;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String ownerName;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String ownerPhone;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String evaluatorName;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String evaluatorPhone;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String address;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private Long supplierId;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private Integer renovationDays;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private LocalDate enterAt;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private LocalDate handoverAt;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private LocalDate openAt;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String pointImageKey;

    // 原型 v3.2 固定特殊尺寸 + 与时消息，可选字段允许清空
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String dimPrice;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String dimDoor;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String dimPoster;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String dimNote;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String infoMsg;

    private String source;
    private LocalDateTime syncedAt;

    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String remark;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Long createdBy;
    private Long updatedBy;

    @TableLogic
    private Integer deleted;
}
