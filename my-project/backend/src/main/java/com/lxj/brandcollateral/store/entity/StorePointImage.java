package com.lxj.brandcollateral.store.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("store_point_image")
public class StorePointImage {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String storeNo;
    private String objectKey;
    private String fileName;
    private Long fileSize;
    private String mime;
    private Long createdBy;
    private LocalDateTime createdAt;
}
