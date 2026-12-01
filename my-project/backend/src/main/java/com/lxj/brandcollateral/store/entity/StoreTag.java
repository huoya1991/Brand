package com.lxj.brandcollateral.store.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("store_tag")
public class StoreTag {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String storeNo;
    private Long tagId;
    private LocalDateTime createdAt;
    private Long createdBy;
}
