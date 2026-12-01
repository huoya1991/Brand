package com.lxj.brandcollateral.goods.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 物料样图（多张）。goods_image 无逻辑删除，按需物理删。
 */
@Data
@TableName("goods_image")
public class GoodsImage {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long goodsId;
    private String objectKey;
    private Integer sort;
    private LocalDateTime createdAt;
}
