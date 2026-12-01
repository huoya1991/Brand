package com.lxj.brandcollateral.goods.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lxj.brandcollateral.goods.entity.GoodsImage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface GoodsImageMapper extends BaseMapper<GoodsImage> {

    /**
     * 批量查询各物料的样图（按 sort、id 排序），供列表取首图。
     */
    @Select("""
            <script>
            SELECT goods_id AS goodsId, object_key AS objectKey
            FROM goods_image
            WHERE goods_id IN
            <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>
            ORDER BY goods_id, sort, id
            </script>
            """)
    List<Map<String, Object>> selectByGoodsIds(@Param("ids") List<Long> ids);
}
