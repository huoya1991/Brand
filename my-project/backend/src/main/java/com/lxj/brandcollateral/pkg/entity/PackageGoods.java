package com.lxj.brandcollateral.pkg.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 推荐包-商品（扁平化，主物料与其子物料均可独立加入）。
 */
@Data
@TableName("package_goods")
public class PackageGoods {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long packageId;
    private Long goodsId;
    private Integer sort;
    private LocalDateTime createdAt;
}
