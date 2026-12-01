package com.lxj.brandcollateral.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lxj.brandcollateral.system.entity.SysUser;
import com.lxj.brandcollateral.system.dto.DeptUserCount;
import com.lxj.brandcollateral.system.dto.RoleUserCount;
import com.lxj.brandcollateral.system.dto.StoreOption;
import com.lxj.brandcollateral.store.dto.SupplierOption;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    /** 登录名唯一索引不区分逻辑删除，校验时需包含历史账号 */
    @Select("SELECT COUNT(*) FROM sys_user WHERE username = #{username} AND id <> #{excludeId}")
    long countByUsernameIncludeDeleted(@Param("username") String username, @Param("excludeId") Long excludeId);

    @Select("SELECT COUNT(*) FROM sys_user WHERE deleted = 0 AND role_code = #{roleCode}")
    long countByRoleCode(@Param("roleCode") String roleCode);

    @Select("SELECT COUNT(*) FROM sys_user WHERE deleted = 0 AND dept_id = #{deptId}")
    long countByDeptId(@Param("deptId") Long deptId);

    @Select("""
            SELECT dept_id AS deptId, COUNT(*) AS total
            FROM sys_user WHERE deleted = 0 AND dept_id IS NOT NULL GROUP BY dept_id
            """)
    List<DeptUserCount> selectDeptUserCounts();

    @Select("""
            SELECT role_code AS roleCode, COUNT(*) AS total
            FROM sys_user WHERE deleted = 0 GROUP BY role_code
            """)
    List<RoleUserCount> selectRoleUserCounts();

    @Select("SELECT id, full_name AS name FROM supplier WHERE deleted = 0 ORDER BY full_name")
    List<SupplierOption> selectSupplierOptions();

    @Select("""
            SELECT id, store_no AS storeNo, store_name AS storeName
            FROM store WHERE deleted = 0 ORDER BY store_no LIMIT 500
            """)
    List<StoreOption> selectStoreOptions();
}
