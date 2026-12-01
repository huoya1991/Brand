package com.lxj.brandcollateral.goods.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 主物料-子物料关联。
 */
@Data
@TableName("goods_sub_rel")
public class GoodsSubRel {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long parentId;
    private Long childId;
    private Integer sort;
    private LocalDateTime createdAt;
}
