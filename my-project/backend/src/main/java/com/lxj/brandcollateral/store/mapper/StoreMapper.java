package com.lxj.brandcollateral.store.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lxj.brandcollateral.store.dto.GoodsRef;
import com.lxj.brandcollateral.store.dto.SupplierOption;
import com.lxj.brandcollateral.store.dto.TagFlatRow;
import com.lxj.brandcollateral.store.entity.Store;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface StoreMapper extends BaseMapper<Store> {

    /** 唯一约束包含已逻辑删除记录，写入前需忽略 deleted 判断 */
    @Select("SELECT COUNT(*) FROM store WHERE store_no = #{storeNo} AND id <> #{excludeId}")
    long countByStoreNo(@Param("storeNo") String storeNo, @Param("excludeId") Long excludeId);

    @Select("""
            <script>
            SELECT COUNT(*) FROM tag
            WHERE deleted = 0 AND status = 'enabled' AND id IN
            <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
            </script>
            """)
    long countValidTags(@Param("ids") List<Long> ids);

    @Select("""
            <script>
            SELECT COUNT(*) FROM goods
            WHERE deleted = 0 AND id IN
            <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
            </script>
            """)
    long countValidGoods(@Param("ids") List<Long> ids);

    /** 门店标签按类型扁平返回，由服务层组装成分组结构 */
    @Select("""
            SELECT tt.id AS type_id, tt.type_name, t.id AS tag_id, t.tag_name
            FROM tag t
            JOIN tag_type tt ON tt.id = t.type_id
            WHERE t.deleted = 0 AND t.status = 'enabled' AND tt.status = 'enabled'
            ORDER BY tt.sort, t.id
            """)
    List<TagFlatRow> selectTagFlat();

    @Select("""
            SELECT id, COALESCE(NULLIF(short_name, ''), full_name) AS name
            FROM supplier
            WHERE deleted = 0 AND enabled = 1
            ORDER BY id DESC
            """)
    List<SupplierOption> selectSupplierOptions();

    @Select("SELECT DISTINCT team FROM store WHERE deleted = 0 AND team IS NOT NULL AND team <> '' ORDER BY team")
    List<String> selectTeams();

    @Select("""
            SELECT g.id, g.goods_no, g.goods_name, g.mode
            FROM goods g
            WHERE g.deleted = 0 AND g.audit_status = 'audited' AND g.shelf_status = 'onshelf'
              AND (#{kw} = '' OR g.goods_no LIKE CONCAT('%', #{kw}, '%')
                   OR g.goods_name LIKE CONCAT('%', #{kw}, '%'))
            ORDER BY g.id DESC
            LIMIT 500
            """)
    List<GoodsRef> selectGoodsOptions(@Param("kw") String keyword);

    @Select("""
            SELECT g.id, g.goods_no, g.goods_name, g.mode
            FROM store_goods_rel r
            JOIN goods g ON g.id = r.goods_id AND g.deleted = 0
            WHERE r.store_no = #{storeNo}
            ORDER BY g.id DESC
            """)
    List<GoodsRef> selectGoodsByStoreNo(@Param("storeNo") String storeNo);
}
