package com.lxj.brandcollateral.system.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.lxj.brandcollateral.system.dto.MenuNode;
import com.lxj.brandcollateral.system.entity.SysRole;
import com.lxj.brandcollateral.system.mapper.SysMenuMapper;
import com.lxj.brandcollateral.system.mapper.SysRoleMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PermissionService {

    private final SysRoleMapper roleMapper;
    private final SysMenuMapper menuMapper;

    public PermissionService(SysRoleMapper roleMapper, SysMenuMapper menuMapper) {
        this.roleMapper = roleMapper;
        this.menuMapper = menuMapper;
    }

    public SysRole roleOf(String roleCode) {
        return roleMapper.selectOne(Wrappers.<SysRole>lambdaQuery()
                .eq(SysRole::getRoleCode, roleCode)
                .eq(SysRole::getStatus, "enabled"));
    }

    public List<String> permsOf(SysRole role) {
        return menuMapper.selectPermCodesByRoleId(role.getId());
    }

    public List<MenuNode> menusOf(SysRole role) {
        return menuMapper.selectMenusByRoleId(role.getId());
    }
}
