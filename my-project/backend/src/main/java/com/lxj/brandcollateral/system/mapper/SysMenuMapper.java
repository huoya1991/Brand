package com.lxj.brandcollateral.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lxj.brandcollateral.system.dto.MenuNode;
import com.lxj.brandcollateral.system.entity.SysMenu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysMenuMapper extends BaseMapper<SysMenu> {

    @Select("""
            SELECT DISTINCT m.perm_code
            FROM sys_role_menu rm
            JOIN sys_menu m ON m.id = rm.menu_id AND m.deleted = 0
            WHERE rm.role_id = #{roleId}
              AND m.perm_code IS NOT NULL
            """)
    List<String> selectPermCodesByRoleId(@Param("roleId") Long roleId);

    @Select("""
            SELECT m.id, m.parent_id, m.menu_name, m.path, rm.perm_level
            FROM sys_role_menu rm
            JOIN sys_menu m ON m.id = rm.menu_id AND m.deleted = 0
            WHERE rm.role_id = #{roleId}
              AND m.menu_type = 'menu'
              AND m.visible = 1
            ORDER BY m.sort
            """)
    List<MenuNode> selectMenusByRoleId(@Param("roleId") Long roleId);
}
