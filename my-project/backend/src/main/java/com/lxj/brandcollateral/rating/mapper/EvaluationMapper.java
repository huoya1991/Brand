package com.lxj.brandcollateral.rating.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lxj.brandcollateral.rating.entity.Evaluation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Mapper
public interface EvaluationMapper extends BaseMapper<Evaluation> {

    /**
     * 按供应商聚合评价数量、平均分与最近评价时间。
     */
    @Select("""
            SELECT supplier_id AS supplierId, COUNT(*) AS evalCount,
                   AVG(overall_score) AS avgScore, MAX(created_at) AS lastEvaluatedAt
            FROM evaluation WHERE deleted = 0 GROUP BY supplier_id
            """)
    List<Map<String, Object>> aggregateBySupplier();

    @Select("SELECT AVG(overall_score) FROM evaluation WHERE supplier_id = #{supplierId} AND deleted = 0")
    BigDecimal avgBySupplier(@Param("supplierId") Long supplierId);

    /**
     * 供应商已完结订单（含每单评价数、当前用户是否已评）。
     */
    @Select("""
            <script>
            SELECT o.id AS orderId, o.order_no AS orderNo, o.order_name AS orderName,
                   o.store_no AS storeNo, st.store_name AS storeName,
                   o.total_fee AS totalFee, o.updated_at AS completedAt,
                   (SELECT COUNT(*) FROM evaluation e WHERE e.order_id = o.id AND e.deleted = 0) AS evalCount,
                   (SELECT COUNT(*) FROM evaluation e WHERE e.order_id = o.id AND e.evaluator_id = #{userId} AND e.deleted = 0) AS myCount
            FROM orders o
            LEFT JOIN store st ON st.store_no = o.store_no AND st.deleted = 0
            WHERE o.deleted = 0 AND o.status = 'COMPLETED' AND o.supplier_id = #{supplierId}
            <if test="keyword != null and keyword != ''">
              AND (o.order_no LIKE CONCAT('%', #{keyword}, '%') OR o.order_name LIKE CONCAT('%', #{keyword}, '%'))
            </if>
            ORDER BY o.updated_at DESC
            </script>
            """)
    Page<Map<String, Object>> selectSupplierOrders(Page<Map<String, Object>> page,
                                                   @Param("supplierId") Long supplierId,
                                                   @Param("keyword") String keyword,
                                                   @Param("userId") Long userId);

    /**
     * 订单的全部评价及评价人姓名、供应商回复。
     */
    @Select("""
            SELECT e.id AS id, e.supplier_id AS supplierId, e.evaluator_id AS evaluatorId,
                   u.real_name AS evaluatorName, e.evaluator_role AS evaluatorRole,
                   e.overall_score AS overallScore, e.delivery_score AS deliveryScore,
                   e.quality_score AS qualityScore, e.content AS content,
                   e.modify_count AS modifyCount, e.created_at AS createdAt, e.updated_at AS updatedAt,
                   r.content AS replyContent, r.replied_at AS replyAt
            FROM evaluation e
            LEFT JOIN sys_user u ON u.id = e.evaluator_id AND u.deleted = 0
            LEFT JOIN evaluation_reply r ON r.evaluation_id = e.id
            WHERE e.order_id = #{orderId} AND e.deleted = 0
            ORDER BY e.created_at ASC
            """)
    List<Map<String, Object>> selectOrderEvaluations(@Param("orderId") Long orderId);

    @Select("SELECT id, order_no AS orderNo, supplier_id AS supplierId, status FROM orders WHERE id = #{id} AND deleted = 0")
    Map<String, Object> selectOrder(@Param("id") Long id);

    @Select("""
            SELECT COUNT(*) FROM evaluation
            WHERE order_id = #{orderId} AND evaluator_id = #{evaluatorId} AND deleted = 0
            """)
    long countByOrderEvaluator(@Param("orderId") Long orderId, @Param("evaluatorId") Long evaluatorId);

    /**
     * 回写供应商综合评分与等级（允许置空）。
     */
    @Update("UPDATE supplier SET score = #{score}, grade = #{grade} WHERE id = #{supplierId}")
    int updateSupplierScore(@Param("supplierId") Long supplierId,
                            @Param("score") BigDecimal score,
                            @Param("grade") String grade);
}
