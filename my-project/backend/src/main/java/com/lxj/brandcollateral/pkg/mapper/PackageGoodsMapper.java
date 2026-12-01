package com.lxj.brandcollateral.pkg.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lxj.brandcollateral.pkg.entity.PackageGoods;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface PackageGoodsMapper extends BaseMapper<PackageGoods> {

    @Select("""
            <script>
            SELECT package_id AS packageId, COUNT(*) AS cnt FROM package_goods
            WHERE package_id IN
            <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>
            GROUP BY package_id
            </script>
            """)
    List<Map<String, Object>> countByPackages(@Param("ids") List<Long> ids);
}
