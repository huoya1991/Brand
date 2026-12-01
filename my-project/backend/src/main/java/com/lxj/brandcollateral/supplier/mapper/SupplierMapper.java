package com.lxj.brandcollateral.supplier.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lxj.brandcollateral.supplier.entity.Supplier;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SupplierMapper extends BaseMapper<Supplier> {

    /**
     * 供应商编号唯一索引不区分逻辑删除，取最大序号时需包含已删除记录，避免编号复用冲突。
     */
    @Select("""
            SELECT COALESCE(MAX(CAST(SUBSTRING(supplier_no, 5) AS UNSIGNED)), 0)
            FROM supplier
            WHERE supplier_no REGEXP '^GYS-[0-9]+$'
            """)
    long maxSupplierNoSeq();

    /**
     * 全称业务唯一：仅在未删除的供应商中校验，已删除记录不占用名称。
     */
    @Select("SELECT COUNT(*) FROM supplier WHERE deleted = 0 AND full_name = #{fullName} AND id <> #{excludeId}")
    long countByFullName(@Param("fullName") String fullName, @Param("excludeId") Long excludeId);

    @Select("SELECT COUNT(*) FROM store WHERE deleted = 0 AND supplier_id = #{id}")
    long countReferencedStores(@Param("id") Long id);

    @Select("SELECT COUNT(*) FROM sys_user WHERE deleted = 0 AND supplier_id = #{id}")
    long countReferencedUsers(@Param("id") Long id);
}
