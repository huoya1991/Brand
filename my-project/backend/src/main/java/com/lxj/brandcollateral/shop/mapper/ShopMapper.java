package com.lxj.brandcollateral.shop.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface ShopMapper {

    /**
     * 已上架推荐包（含适配范围，供命中规则过滤）。
     */
    @Select("""
            SELECT id AS id, package_name AS name, tags AS tags,
                   team_codes AS teamCodes, store_modes AS storeModes
            FROM package WHERE deleted = 0 AND status = 'onshelf' ORDER BY id DESC
            """)
    List<Map<String, Object>> selectShelfPackages();

    /**
     * 门店适配范围：战队、店模式。
     */
    @Select("SELECT team AS team, store_mode AS storeMode FROM store WHERE deleted = 0 AND store_no = #{storeNo} LIMIT 1")
    Map<String, Object> selectStoreScope(@Param("storeNo") String storeNo);

    /**
     * 门店标签名称（推荐包命中按标签名称比对）。
     */
    @Select("""
            SELECT t.tag_name AS tagName
            FROM store_tag st JOIN tag t ON t.id = st.tag_id AND t.deleted = 0
            WHERE st.store_no = #{storeNo}
            """)
    List<String> selectStoreTagNames(@Param("storeNo") String storeNo);

    @Select("""
            <script>
            SELECT pt.package_id AS packageId, t.tag_name AS tagName
            FROM package_tag pt JOIN tag t ON t.id = pt.tag_id AND t.deleted = 0
            WHERE pt.package_id IN
            <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>
            </script>
            """)
    List<Map<String, Object>> selectPackageTags(@Param("ids") List<Long> ids);

    @Select("""
            <script>
            SELECT pg.package_id AS packageId, g.id AS id, g.goods_no AS goodsNo, g.goods_name AS goodsName,
                   g.goods_type AS goodsType, g.mode AS mode, g.area AS area, g.tags AS tags,
                   g.price AS price, g.unit AS unit, g.custom_text AS customText,
                   g.width_mm AS widthMm, g.height_mm AS heightMm,
                   g.width_op AS widthOp, g.height_op AS heightOp
            FROM package_goods pg JOIN goods g ON g.id = pg.goods_id AND g.deleted = 0
            WHERE pg.package_id IN
            <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>
            ORDER BY pg.package_id, pg.sort, g.id
            </script>
            """)
    List<Map<String, Object>> selectPackageGoods(@Param("ids") List<Long> ids);

    /**
     * 报货可选取菜品（菜品管理数据源），门店角色按所属门店过滤。
     */
    @Select("""
            <script>
            SELECT d.id AS id, d.store_no AS storeNo, s.store_name AS storeName,
                   d.name_cn AS nameCn, d.name_en AS nameEn, d.price AS price
            FROM dish d
            LEFT JOIN store s ON s.store_no = d.store_no AND s.deleted = 0
            WHERE d.deleted = 0
            <if test="storeNo != null and storeNo != ''">
              AND d.store_no = #{storeNo}
            </if>
            <if test="keyword != null and keyword != ''">
              AND (d.name_cn LIKE CONCAT('%', #{keyword}, '%')
                   OR d.name_en LIKE CONCAT('%', #{keyword}, '%')
                   OR s.store_name LIKE CONCAT('%', #{keyword}, '%'))
            </if>
            ORDER BY d.id DESC
            LIMIT 50
            </script>
            """)
    List<Map<String, Object>> selectDishes(@Param("storeNo") String storeNo, @Param("keyword") String keyword);

    @Select("SELECT store_no AS storeNo, store_name AS storeName, owner_name AS ownerName FROM store WHERE deleted = 0 ORDER BY store_no")
    List<Map<String, Object>> selectStorePool();
}
