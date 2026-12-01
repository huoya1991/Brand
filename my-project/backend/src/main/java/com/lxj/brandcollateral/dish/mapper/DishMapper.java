package com.lxj.brandcollateral.dish.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lxj.brandcollateral.dish.entity.Dish;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface DishMapper extends BaseMapper<Dish> {

    /**
     * 批量查询门店名称（用于列表渲染 store_no → store_name）。
     */
    @Select("""
            <script>
            SELECT store_no, store_name FROM store WHERE deleted = 0 AND store_no IN
            <foreach collection='storeNos' item='no' open='(' separator=',' close=')'>#{no}</foreach>
            </script>
            """)
    List<Map<String, Object>> selectStoreNames(@Param("storeNos") List<String> storeNos);

    /**
     * 查询全部门店编号与名称，用于新增/编辑菜品时门店下拉选择。
     */
    @Select("SELECT store_no, store_name FROM store WHERE deleted = 0 ORDER BY store_no")
    List<Map<String, Object>> selectAllStoreOptions();
}
