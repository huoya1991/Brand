package com.lxj.brandcollateral.shop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lxj.brandcollateral.shop.entity.Orders;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface OrdersMapper extends BaseMapper<Orders> {

    /**
     * 当日最大订单序号（包含已删除订单，避免删除后重新生成订单号冲突）。
     * 订单号格式：yyyy-MM-dd-0001，序号从第 12 位开始。
     */
    @Select("""
            SELECT COALESCE(MAX(CAST(SUBSTRING(order_no, 12) AS UNSIGNED)), 0)
            FROM orders
            WHERE order_no LIKE CONCAT(#{ymd}, '-%')
            """)
    int selectMaxSeqOfDay(@Param("ymd") String ymd);
}
