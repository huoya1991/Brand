package com.lxj.brandcollateral.store.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("store_special_size")
public class StoreSpecialSize {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String storeNo;
    private String sizeName;
    private Integer widthMm;
    private Integer heightMm;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    @TableLogic
    private Integer deleted;
}
