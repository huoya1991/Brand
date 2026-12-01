package com.lxj.brandcollateral.dish.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("dish")
public class Dish {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String storeNo;
    private String nameCn;

    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String nameEn;

    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private BigDecimal price;

    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private String archiveKey;

    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Long createdBy;
    private Long updatedBy;

    @TableLogic
    private Integer deleted;
}
