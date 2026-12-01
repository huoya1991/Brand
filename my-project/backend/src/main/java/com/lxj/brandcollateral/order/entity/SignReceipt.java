package com.lxj.brandcollateral.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 签收单：售后补发可多次上传，以 isLatest 标记最新。
 */
@Data
@TableName("sign_receipt")
public class SignReceipt {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private String source;
    private String fileKey;
    private LocalDateTime signedAt;
    private Integer isLatest;
    private Long uploaderId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
