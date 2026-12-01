package com.lxj.brandcollateral.pkg.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lxj.brandcollateral.pkg.entity.PackageEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface PackageMapper extends BaseMapper<PackageEntity> {

    @Select("""
            SELECT p.id AS id, p.package_name AS packageName, p.tags AS tags, p.status AS status,
                   p.team_codes AS teamCodes, p.store_modes AS storeModes, p.created_at AS createdAt,
                   u.real_name AS creatorName
            FROM package p LEFT JOIN sys_user u ON u.id = p.creator_id AND u.deleted = 0
            WHERE p.deleted = 0
            ORDER BY p.created_at DESC, p.id DESC
            """)
    List<Map<String, Object>> selectPackages();

    @Select("""
            SELECT p.id AS id, p.package_name AS packageName, p.tags AS tags, p.status AS status,
                   p.team_codes AS teamCodes, p.store_modes AS storeModes, p.created_at AS createdAt,
                   u.real_name AS creatorName
            FROM package p LEFT JOIN sys_user u ON u.id = p.creator_id AND u.deleted = 0
            WHERE p.deleted = 0 AND p.id = #{id}
            """)
    Map<String, Object> selectPackageById(@Param("id") Long id);

    @Select("""
            SELECT g.id AS id, g.goods_no AS goodsNo, g.goods_name AS goodsName, g.goods_type AS goodsType,
                   g.mode AS mode, g.material AS material, g.width_mm AS widthMm, g.height_mm AS heightMm,
                   g.price AS price, g.unit AS unit, NULL AS parentId, NULL AS parentName
            FROM package_goods pg JOIN goods g ON g.id = pg.goods_id AND g.deleted = 0
            WHERE pg.package_id = #{packageId}
            ORDER BY pg.sort, g.id
            """)
    List<Map<String, Object>> selectPackageGoods(@Param("packageId") Long packageId);

    /**
     * 可选商品池：已审核且已上架的物料，以及它们的子物料。
     * 商品口径扁平化（v3.1）：子物料可独立勾选，parentId/parentName 供弹窗分组展示；
     * 子物料自身模式为空时继承主商品模式，便于筛选与报货展示。
     */
    @Select("""
            SELECT * FROM (
              SELECT m.id AS id, m.goods_no AS goodsNo, m.goods_name AS goodsName, m.goods_type AS goodsType,
                     m.mode AS mode, m.material AS material, m.width_mm AS widthMm, m.height_mm AS heightMm,
                     m.price AS price, m.unit AS unit, NULL AS parentId, NULL AS parentName
              FROM goods m
              WHERE m.deleted = 0 AND m.audit_status = 'audited' AND m.shelf_status = 'onshelf'
                AND m.id NOT IN (SELECT child_id FROM goods_sub_rel)
              UNION ALL
              SELECT c.id AS id, c.goods_no AS goodsNo, c.goods_name AS goodsName, c.goods_type AS goodsType,
                     COALESCE(c.mode, m.mode) AS mode, c.material AS material,
                     c.width_mm AS widthMm, c.height_mm AS heightMm,
                     c.price AS price, c.unit AS unit, m.id AS parentId, m.goods_name AS parentName
              FROM goods m
              JOIN goods_sub_rel r ON r.parent_id = m.id
              JOIN goods c ON c.id = r.child_id AND c.deleted = 0
              WHERE m.deleted = 0 AND m.audit_status = 'audited' AND m.shelf_status = 'onshelf'
            ) t
            ORDER BY IF(t.parentId IS NULL, t.id, t.parentId), t.parentId IS NOT NULL, t.goodsNo
            """)
    List<Map<String, Object>> selectGoodsPool();
}
