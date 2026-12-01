package com.lxj.brandcollateral.rating.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 供应商对评价的回复。evaluation_reply 无逻辑删除字段，一条评价对应一条回复（存在则更新）。
 */
@Data
@TableName("evaluation_reply")
public class EvaluationReply {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long evaluationId;
    private Long supplierId;
    private String content;
    private LocalDateTime repliedAt;
    private LocalDateTime createdAt;
}
