package com.lxj.brandcollateral.system.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.lxj.brandcollateral.common.api.ErrorCode;
import com.lxj.brandcollateral.common.exception.BizException;
import com.lxj.brandcollateral.system.dto.RoleMenuCount;
import com.lxj.brandcollateral.system.dto.RoleRow;
import com.lxj.brandcollateral.system.dto.RoleSaveRequest;
import com.lxj.brandcollateral.system.dto.RoleUserCount;
import com.lxj.brandcollateral.system.entity.SysMenu;
import com.lxj.brandcollateral.system.entity.SysRole;
import com.lxj.brandcollateral.system.entity.SysRoleMenu;
import com.lxj.brandcollateral.system.mapper.SysMenuMapper;
import com.lxj.brandcollateral.system.mapper.SysRoleMapper;
import com.lxj.brandcollateral.system.mapper.SysRoleMenuMapper;
import com.lxj.brandcollateral.system.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class RoleService {

    private static final Set<String> SCOPES = Set.of("all", "region", "team", "store", "supplier");
    private static final Set<String> STATUS = Set.of("enabled", "disabled");
    private static final String ADMIN_ROLE = "admin";

    private final SysRoleMapper roleMapper;
    private final SysRoleMenuMapper roleMenuMapper;
    private final SysMenuMapper menuMapper;
    private final SysUserMapper userMapper;

    public RoleService(SysRoleMapper roleMapper, SysRoleMenuMapper roleMenuMapper,
                       SysMenuMapper menuMapper, SysUserMapper userMapper) {
        this.roleMapper = roleMapper;
        this.roleMenuMapper = roleMenuMapper;
        this.menuMapper = menuMapper;
        this.userMapper = userMapper;
    }

    public List<RoleRow> list() {
        List<SysRole> roles = roleMapper.selectList(Wrappers.<SysRole>lambdaQuery()
                .orderByAsc(SysRole::getSort).orderByAsc(SysRole::getId));
        Map<String, Long> userCounts = new HashMap<>();
        for (RoleUserCount item : userMapper.selectRoleUserCounts()) {
            userCounts.put(item.roleCode(), item.total());
        }
        Map<Long, Long> menuCounts = new HashMap<>();
        for (RoleMenuCount item : roleMenuMapper.selectRoleMenuCounts()) {
            menuCounts.put(item.roleId(), item.total());
        }
        return roles.stream().map(role -> new RoleRow(role.getId(), role.getRoleCode(), role.getRoleName(),
                role.getDataScope(), role.getSort(), role.getStatus(), role.getRemark(),
                userCounts.getOrDefault(role.getRoleCode(), 0L),
                menuCounts.getOrDefault(role.getId(), 0L))).toList();
    }

    public List<Long> menuIds(Long roleId) {
        requireRole(roleId);
        return roleMenuMapper.selectMenuIdsByRoleId(roleId);
    }

    public Long create(RoleSaveRequest request) {
        if (roleMapper.selectCount(Wrappers.<SysRole>lambdaQuery()
                .eq(SysRole::getRoleCode, request.getRoleCode().trim())) > 0) {
            throw new BizException(ErrorCode.CONFLICT, "角色编码已存在");
        }
        SysRole role = new SysRole();
        applyFields(role, request, true);
        roleMapper.insert(role);
        return role.getId();
    }

    public void update(Long id, RoleSaveRequest request) {
        SysRole role = requireRole(id);
        String oldCode = role.getRoleCode();
        if (ADMIN_ROLE.equals(oldCode) && !ADMIN_ROLE.equals(request.getRoleCode().trim())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "系统管理员角色编码不可修改");
        }
        if (roleMapper.selectCount(Wrappers.<SysRole>lambdaQuery()
                .eq(SysRole::getRoleCode, request.getRoleCode().trim())
                .ne(SysRole::getId, id)) > 0) {
            throw new BizException(ErrorCode.CONFLICT, "角色编码已存在");
        }
        applyFields(role, request, false);
        roleMapper.updateById(role);
    }

    @Transactional
    public void delete(Long id) {
        SysRole role = requireRole(id);
        if (ADMIN_ROLE.equals(role.getRoleCode())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "系统管理员角色不可删除");
        }
        if (userMapper.countByRoleCode(role.getRoleCode()) > 0) {
            throw new BizException(ErrorCode.CONFLICT, "该角色下存在用户，请先调整用户角色");
        }
        roleMenuMapper.delete(Wrappers.<SysRoleMenu>lambdaQuery().eq(SysRoleMenu::getRoleId, id));
        roleMapper.deleteById(id);
    }

    @Transactional
    public void saveMenus(Long roleId, List<Long> menuIds) {
        SysRole role = requireRole(roleId);
        if (ADMIN_ROLE.equals(role.getRoleCode())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "系统管理员角色权限已锁定，不可修改");
        }
        List<Long> ids = menuIds == null ? List.of()
                : menuIds.stream().filter(Objects::nonNull).distinct().toList();
        if (!ids.isEmpty()) {
            List<SysMenu> menus = menuMapper.selectBatchIds(ids);
            if (menus.size() != ids.size()) {
                throw new BizException(ErrorCode.BAD_REQUEST, "存在无效的菜单或按钮");
            }
        }
        roleMenuMapper.delete(Wrappers.<SysRoleMenu>lambdaQuery().eq(SysRoleMenu::getRoleId, roleId));
        for (Long menuId : ids) {
            SysRoleMenu relation = new SysRoleMenu();
            relation.setRoleId(roleId);
            relation.setMenuId(menuId);
            relation.setPermLevel("edit");
            roleMenuMapper.insert(relation);
        }
    }

    private void applyFields(SysRole role, RoleSaveRequest request, boolean creating) {
        role.setRoleCode(request.getRoleCode().trim());
        role.setRoleName(request.getRoleName().trim());
        if (!SCOPES.contains(request.getDataScope())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "数据范围不合法");
        }
        role.setDataScope(request.getDataScope());
        role.setSort(request.getSort() == null ? 0 : request.getSort());
        String status = StringUtils.hasText(request.getStatus()) ? request.getStatus() : "enabled";
        if (!STATUS.contains(status)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "角色状态不合法");
        }
        role.setStatus(status);
        role.setRemark(StringUtils.hasText(request.getRemark()) ? request.getRemark().trim() : null);
    }

    private SysRole requireRole(Long id) {
        SysRole role = roleMapper.selectById(id);
        if (role == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "角色不存在");
        }
        return role;
    }
}
