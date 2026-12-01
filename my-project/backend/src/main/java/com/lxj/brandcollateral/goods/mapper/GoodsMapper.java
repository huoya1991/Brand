package com.lxj.brandcollateral.goods.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lxj.brandcollateral.goods.entity.Goods;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface GoodsMapper extends BaseMapper<Goods> {

    /**
     * 物料编码唯一索引不区分逻辑删除，取最大序号时包含已删除记录，避免编号复用。
     */
    @Select("""
            SELECT COALESCE(MAX(CAST(SUBSTRING(goods_no, 4) AS UNSIGNED)), 1000)
            FROM goods WHERE goods_no REGEXP '^WL-[0-9]+$'
            """)
    long maxGoodsNoSeq();

    @Select("""
            <script>
            SELECT parent_id AS parentId, COUNT(*) AS cnt FROM goods_sub_rel
            WHERE parent_id IN
            <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>
            GROUP BY parent_id
            </script>
            """)
    List<Map<String, Object>> countChildrenByParents(@Param("ids") List<Long> ids);

    @Select("""
            SELECT g.id AS id, g.goods_no AS goodsNo, g.goods_name AS goodsName, g.goods_type AS goodsType,
                   g.material AS material, g.width_mm AS widthMm, g.width_op AS widthOp,
                   g.height_mm AS heightMm, g.height_op AS heightOp,
                   g.price AS price, g.unit AS unit, g.audit_status AS auditStatus, g.shelf_status AS shelfStatus
            FROM goods_sub_rel r
            JOIN goods g ON g.id = r.child_id AND g.deleted = 0
            WHERE r.parent_id = #{parentId}
            ORDER BY r.sort
            """)
    List<Map<String, Object>> selectChildren(@Param("parentId") Long parentId);

    @Select("SELECT store_no AS storeNo, store_name AS storeName FROM store WHERE deleted = 0 ORDER BY store_no")
    List<Map<String, Object>> selectStoreOptions();

    @Select("SELECT DISTINCT tag_name FROM tag WHERE deleted = 0 ORDER BY tag_name")
    List<String> selectTagNames();

    @Select("""
            SELECT id AS id, CONCAT(goods_no, ' ', goods_name) AS label
            FROM goods
            WHERE deleted = 0 AND audit_status = 'audited'
              AND id NOT IN (SELECT child_id FROM goods_sub_rel)
            ORDER BY goods_no
            """)
    List<Map<String, Object>> selectGoodsPool();
}
