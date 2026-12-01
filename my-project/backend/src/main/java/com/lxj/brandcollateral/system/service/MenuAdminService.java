package com.lxj.brandcollateral.system.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.lxj.brandcollateral.common.api.ErrorCode;
import com.lxj.brandcollateral.common.exception.BizException;
import com.lxj.brandcollateral.system.dto.MenuRow;
import com.lxj.brandcollateral.system.dto.MenuSaveRequest;
import com.lxj.brandcollateral.system.entity.SysMenu;
import com.lxj.brandcollateral.system.mapper.SysMenuMapper;
import com.lxj.brandcollateral.system.mapper.SysRoleMenuMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class MenuAdminService {

    private static final Set<String> TYPES = Set.of("menu", "button");

    private final SysMenuMapper menuMapper;
    private final SysRoleMenuMapper roleMenuMapper;

    public MenuAdminService(SysMenuMapper menuMapper, SysRoleMenuMapper roleMenuMapper) {
        this.menuMapper = menuMapper;
        this.roleMenuMapper = roleMenuMapper;
    }

    public List<MenuRow> tree() {
        List<SysMenu> menus = menuMapper.selectList(Wrappers.<SysMenu>lambdaQuery()
                .orderByAsc(SysMenu::getSort)
                .orderByAsc(SysMenu::getId));
        Map<Long, MenuRow> nodes = new LinkedHashMap<>();
        for (SysMenu menu : menus) {
            MenuRow row = new MenuRow();
            row.setId(menu.getId());
            row.setParentId(menu.getParentId());
            row.setMenuCode(menu.getMenuCode());
            row.setMenuName(menu.getMenuName());
            row.setMenuType(menu.getMenuType());
            row.setPath(menu.getPath());
            row.setPermCode(menu.getPermCode());
            row.setSort(menu.getSort());
            row.setVisible(menu.getVisible());
            nodes.put(menu.getId(), row);
        }
        for (MenuRow row : nodes.values()) {
            MenuRow parent = nodes.get(row.getParentId());
            if (parent == null) {
                row.setParentId(0L);
            } else {
                parent.getChildren().add(row);
            }
        }
        return nodes.values().stream().filter(row -> row.getParentId() == 0L).toList();
    }

    public Long create(MenuSaveRequest request) {
        String type = normalizeType(request.getMenuType());
        checkParent(request.getParentId(), type, null);
        checkCode(request.getMenuCode(), null);
        SysMenu menu = new SysMenu();
        applyFields(menu, request, type);
        menuMapper.insert(menu);
        return menu.getId();
    }

    public void update(Long id, MenuSaveRequest request) {
        SysMenu menu = requireMenu(id);
        String type = normalizeType(request.getMenuType());
        if (Objects.equals(request.getParentId(), id)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "上级不能是自身");
        }
        checkParent(request.getParentId(), type, id);
        checkCode(request.getMenuCode(), id);
        applyFields(menu, request, type);
        menuMapper.updateById(menu);
    }

    public void delete(Long id) {
        requireMenu(id);
        if (menuMapper.selectCount(Wrappers.<SysMenu>lambdaQuery().eq(SysMenu::getParentId, id)) > 0) {
            throw new BizException(ErrorCode.CONFLICT, "请先删除下级菜单或按钮");
        }
        if (roleMenuMapper.countByMenuId(id) > 0) {
            throw new BizException(ErrorCode.CONFLICT, "该菜单已分配给角色，请先在角色管理中取消授权");
        }
        menuMapper.deleteById(id);
    }

    private void applyFields(SysMenu menu, MenuSaveRequest request, String type) {
        menu.setParentId(request.getParentId() == null ? 0L : request.getParentId());
        menu.setMenuCode(request.getMenuCode().trim());
        menu.setMenuName(request.getMenuName().trim());
        menu.setMenuType(type);
        if ("button".equals(type)) {
            menu.setPath(null);
            menu.setVisible(1);
        } else {
            menu.setPath(trimToNull(request.getPath()));
            menu.setVisible(request.getVisible() == null ? 1 : request.getVisible() == 0 ? 0 : 1);
        }
        menu.setPermCode(trimToNull(request.getPermCode()));
        menu.setSort(request.getSort() == null ? 0 : request.getSort());
    }

    private void checkParent(Long parentId, String type, Long selfId) {
        if ("button".equals(type)) {
            if (parentId == null || parentId == 0L) {
                throw new BizException(ErrorCode.BAD_REQUEST, "按钮必须挂在菜单下");
            }
            SysMenu parent = requireMenu(parentId);
            if (!"menu".equals(parent.getMenuType())) {
                throw new BizException(ErrorCode.BAD_REQUEST, "按钮的上级必须是菜单");
            }
            return;
        }
        if (parentId == null || parentId == 0L) {
            return;
        }
        SysMenu parent = requireMenu(parentId);
        if ("button".equals(parent.getMenuType())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "菜单不能挂在按钮下");
        }
        Long cursor = parent.getParentId();
        while (cursor != null && cursor != 0L) {
            if (Objects.equals(cursor, selfId)) {
                throw new BizException(ErrorCode.BAD_REQUEST, "上级不能是自身的下级菜单");
            }
            SysMenu node = menuMapper.selectById(cursor);
            if (node == null) {
                break;
            }
            cursor = node.getParentId();
        }
    }

    private void checkCode(String menuCode, Long excludeId) {
        long count = menuMapper.selectCount(Wrappers.<SysMenu>lambdaQuery()
                .eq(SysMenu::getMenuCode, menuCode.trim())
                .ne(excludeId != null, SysMenu::getId, excludeId));
        if (count > 0) {
            throw new BizException(ErrorCode.CONFLICT, "菜单编码已存在");
        }
    }

    private String normalizeType(String type) {
        if (!TYPES.contains(type)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "菜单类型仅支持 menu / button");
        }
        return type;
    }

    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }

    private SysMenu requireMenu(Long id) {
        SysMenu menu = menuMapper.selectById(id);
        if (menu == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "菜单不存在");
        }
        return menu;
    }
}
