package com.lxj.brandcollateral.supplier.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("supplier")
public class Supplier {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String supplierNo;
    private String fullName;
    private String shortName;

    // 以下可选字段允许被清空，更新时显式置 null
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String category;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String contactName;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String contactPhone;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String address;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private LocalDate coopStart;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private LocalDate coopEnd;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String licenseKey;
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String remark;

    private String coopStatus;
    private Integer enabled;
    private BigDecimal score;
    private String grade;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Long createdBy;
    private Long updatedBy;

    @TableLogic
    private Integer deleted;
}
