package com.lxj.brandcollateral.rating.entity;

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
@TableName("evaluation")
public class Evaluation {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private Long supplierId;
    private Long evaluatorId;
    private String evaluatorRole;

    private BigDecimal overallScore;

    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private BigDecimal deliveryScore;

    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private BigDecimal qualityScore;

    private String content;

    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private LocalDateTime signedAt;

    private BigDecimal weight;
    private String status;
    private Integer modifyCount;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
