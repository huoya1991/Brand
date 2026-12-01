package com.lxj.brandcollateral.system;

import com.lxj.brandcollateral.common.api.PageResult;
import com.lxj.brandcollateral.common.api.R;
import com.lxj.brandcollateral.security.LoginUser;
import com.lxj.brandcollateral.system.dto.DeptNode;
import com.lxj.brandcollateral.system.dto.DeptSaveRequest;
import com.lxj.brandcollateral.system.dto.MenuNode;
import com.lxj.brandcollateral.system.dto.MenuRow;
import com.lxj.brandcollateral.system.dto.MenuSaveRequest;
import com.lxj.brandcollateral.system.dto.PasswordResetRequest;
import com.lxj.brandcollateral.system.dto.RoleMenuSaveRequest;
import com.lxj.brandcollateral.system.dto.RoleRow;
import com.lxj.brandcollateral.system.dto.RoleSaveRequest;
import com.lxj.brandcollateral.system.dto.UserOptions;
import com.lxj.brandcollateral.system.dto.UserQuery;
import com.lxj.brandcollateral.system.dto.UserRow;
import com.lxj.brandcollateral.system.dto.UserSaveRequest;
import com.lxj.brandcollateral.system.dto.UserStatusRequest;
import com.lxj.brandcollateral.system.entity.SysRole;
import com.lxj.brandcollateral.system.service.DeptService;
import com.lxj.brandcollateral.system.service.MenuAdminService;
import com.lxj.brandcollateral.system.service.PermissionService;
import com.lxj.brandcollateral.system.service.RoleService;
import com.lxj.brandcollateral.system.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/system")
public class SystemController {

    private final PermissionService permissionService;
    private final UserService userService;
    private final DeptService deptService;
    private final RoleService roleService;
    private final MenuAdminService menuAdminService;

    public SystemController(PermissionService permissionService, UserService userService,
                            DeptService deptService, RoleService roleService,
                            MenuAdminService menuAdminService) {
        this.permissionService = permissionService;
        this.userService = userService;
        this.deptService = deptService;
        this.roleService = roleService;
        this.menuAdminService = menuAdminService;
    }

    /**
     * 当前登录人可见菜单，每次实时读取，权限调整后无需重新登录。
     */
    @GetMapping("/menus")
    public R<List<MenuNode>> menus(@AuthenticationPrincipal LoginUser loginUser) {
        SysRole role = permissionService.roleOf(loginUser.getRoleCode());
        return R.ok(permissionService.menusOf(role));
    }

    // ------------------------------------------------------------------
    // 用户管理
    // ------------------------------------------------------------------

    @GetMapping("/users")
    @PreAuthorize("hasAuthority('user:view')")
    public R<PageResult<UserRow>> users(UserQuery query) {
        return R.ok(userService.page(query));
    }

    @GetMapping("/users/options")
    @PreAuthorize("hasAuthority('user:view')")
    public R<UserOptions> userOptions() {
        return R.ok(userService.options());
    }

    @PostMapping("/users")
    @PreAuthorize("hasAuthority('user:create')")
    public R<Long> createUser(@Valid @RequestBody UserSaveRequest request) {
        return R.ok(userService.create(request));
    }

    @PutMapping("/users/{id}")
    @PreAuthorize("hasAuthority('user:edit')")
    public R<Void> updateUser(@PathVariable Long id, @Valid @RequestBody UserSaveRequest request,
                              @AuthenticationPrincipal LoginUser user) {
        userService.update(id, request, user);
        return R.ok();
    }

    @PutMapping("/users/{id}/status")
    @PreAuthorize("hasAuthority('user:status')")
    public R<Void> updateUserStatus(@PathVariable Long id, @RequestBody UserStatusRequest request,
                                    @AuthenticationPrincipal LoginUser user) {
        userService.updateStatus(id, request.status(), user);
        return R.ok();
    }

    @PutMapping("/users/{id}/password")
    @PreAuthorize("hasAuthority('user:reset')")
    public R<Void> resetPassword(@PathVariable Long id, @RequestBody PasswordResetRequest request) {
        userService.resetPassword(id, request.password());
        return R.ok();
    }

    @DeleteMapping("/users/{id}")
    @PreAuthorize("hasAuthority('user:delete')")
    public R<Void> deleteUser(@PathVariable Long id, @AuthenticationPrincipal LoginUser user) {
        userService.delete(id, user);
        return R.ok();
    }

    // ------------------------------------------------------------------
    // 组织（部门）管理
    // ------------------------------------------------------------------

    @GetMapping("/depts")
    @PreAuthorize("hasAuthority('dept:view')")
    public R<List<DeptNode>> depts() {
        return R.ok(deptService.tree());
    }

    @PostMapping("/depts")
    @PreAuthorize("hasAuthority('dept:create')")
    public R<Long> createDept(@Valid @RequestBody DeptSaveRequest request) {
        return R.ok(deptService.create(request));
    }

    @PutMapping("/depts/{id}")
    @PreAuthorize("hasAuthority('dept:edit')")
    public R<Void> updateDept(@PathVariable Long id, @Valid @RequestBody DeptSaveRequest request) {
        deptService.update(id, request);
        return R.ok();
    }

    @DeleteMapping("/depts/{id}")
    @PreAuthorize("hasAuthority('dept:delete')")
    public R<Void> deleteDept(@PathVariable Long id) {
        deptService.delete(id);
        return R.ok();
    }

    // ------------------------------------------------------------------
    // 角色管理
    // ------------------------------------------------------------------

    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('role:view')")
    public R<List<RoleRow>> roles() {
        return R.ok(roleService.list());
    }

    @GetMapping("/roles/{id}/menus")
    @PreAuthorize("hasAuthority('role:view')")
    public R<List<Long>> roleMenus(@PathVariable Long id) {
        return R.ok(roleService.menuIds(id));
    }

    @PostMapping("/roles")
    @PreAuthorize("hasAuthority('role:create')")
    public R<Long> createRole(@Valid @RequestBody RoleSaveRequest request) {
        return R.ok(roleService.create(request));
    }

    @PutMapping("/roles/{id}")
    @PreAuthorize("hasAuthority('role:edit')")
    public R<Void> updateRole(@PathVariable Long id, @Valid @RequestBody RoleSaveRequest request) {
        roleService.update(id, request);
        return R.ok();
    }

    @PutMapping("/roles/{id}/menus")
    @PreAuthorize("hasAuthority('role:assign')")
    public R<Void> saveRoleMenus(@PathVariable Long id, @RequestBody RoleMenuSaveRequest request) {
        roleService.saveMenus(id, request.menuIds());
        return R.ok();
    }

    @DeleteMapping("/roles/{id}")
    @PreAuthorize("hasAuthority('role:delete')")
    public R<Void> deleteRole(@PathVariable Long id) {
        roleService.delete(id);
        return R.ok();
    }

    // ------------------------------------------------------------------
    // 菜单管理（含按钮）
    // ------------------------------------------------------------------

    @GetMapping("/menus/tree")
    @PreAuthorize("hasAuthority('menu:view')")
    public R<List<MenuRow>> menuTree() {
        return R.ok(menuAdminService.tree());
    }

    @PostMapping("/menus")
    @PreAuthorize("hasAuthority('menu:create')")
    public R<Long> createMenu(@Valid @RequestBody MenuSaveRequest request) {
        return R.ok(menuAdminService.create(request));
    }

    @PutMapping("/menus/{id}")
    @PreAuthorize("hasAuthority('menu:edit')")
    public R<Void> updateMenu(@PathVariable Long id, @Valid @RequestBody MenuSaveRequest request) {
        menuAdminService.update(id, request);
        return R.ok();
    }

    @DeleteMapping("/menus/{id}")
    @PreAuthorize("hasAuthority('menu:delete')")
    public R<Void> deleteMenu(@PathVariable Long id) {
        menuAdminService.delete(id);
        return R.ok();
    }
}
