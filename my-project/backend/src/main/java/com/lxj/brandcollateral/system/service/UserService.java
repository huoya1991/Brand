package com.lxj.brandcollateral.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lxj.brandcollateral.common.api.ErrorCode;
import com.lxj.brandcollateral.common.api.PageResult;
import com.lxj.brandcollateral.common.exception.BizException;
import com.lxj.brandcollateral.security.LoginUser;
import com.lxj.brandcollateral.store.dto.SupplierOption;
import com.lxj.brandcollateral.system.dto.UserOptions;
import com.lxj.brandcollateral.system.dto.UserQuery;
import com.lxj.brandcollateral.system.dto.UserRow;
import com.lxj.brandcollateral.system.dto.UserSaveRequest;
import com.lxj.brandcollateral.system.entity.SysDept;
import com.lxj.brandcollateral.system.entity.SysRole;
import com.lxj.brandcollateral.system.entity.SysUser;
import com.lxj.brandcollateral.system.mapper.SysDeptMapper;
import com.lxj.brandcollateral.system.mapper.SysRoleMapper;
import com.lxj.brandcollateral.system.mapper.SysUserMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class UserService {

    private static final int MAX_PAGE_SIZE = 50;
    private static final Set<String> STATUS = Set.of("enabled", "disabled");
    private static final Set<String> SCOPED_ROLES = Set.of("supplier", "factory", "store");
    private static final String ADMIN_USERNAME = "admin";

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysDeptMapper deptMapper;
    private final DeptService deptService;
    private final PasswordEncoder passwordEncoder;

    public UserService(SysUserMapper userMapper, SysRoleMapper roleMapper, SysDeptMapper deptMapper,
                       DeptService deptService, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.deptMapper = deptMapper;
        this.deptService = deptService;
        this.passwordEncoder = passwordEncoder;
    }

    public PageResult<UserRow> page(UserQuery query) {
        int pageNo = query.getPage() == null || query.getPage() < 1 ? 1 : query.getPage();
        int size = query.getSize() == null || query.getSize() < 1 ? 10 : Math.min(query.getSize(), MAX_PAGE_SIZE);

        LambdaQueryWrapper<SysUser> wrapper = Wrappers.lambdaQuery();
        if (StringUtils.hasText(query.getKeyword())) {
            String keyword = query.getKeyword().trim();
            wrapper.and(w -> w.like(SysUser::getUsername, keyword)
                    .or().like(SysUser::getRealName, keyword)
                    .or().like(SysUser::getPhone, keyword));
        }
        wrapper.eq(StringUtils.hasText(query.getStatus()), SysUser::getStatus, query.getStatus())
                .eq(StringUtils.hasText(query.getRoleCode()), SysUser::getRoleCode, query.getRoleCode())
                .eq(query.getDeptId() != null, SysUser::getDeptId, query.getDeptId())
                .orderByDesc(SysUser::getCreatedAt)
                .orderByDesc(SysUser::getId);

        Page<SysUser> result = userMapper.selectPage(new Page<>(pageNo, size), wrapper);
        Map<String, String> roleNames = new HashMap<>();
        for (SysRole role : roleMapper.selectList(Wrappers.<SysRole>lambdaQuery())) {
            roleNames.put(role.getRoleCode(), role.getRoleName());
        }
        Map<Long, String> deptNames = new HashMap<>();
        for (SysDept dept : deptMapper.selectList(Wrappers.<SysDept>lambdaQuery().eq(SysDept::getDeleted, 0))) {
            deptNames.put(dept.getId(), dept.getDeptName());
        }
        Map<Long, String> supplierNames = new HashMap<>();
        for (SupplierOption item : userMapper.selectSupplierOptions()) {
            supplierNames.put(item.id(), item.name());
        }
        List<UserRow> rows = result.getRecords().stream().map(user -> new UserRow(
                user.getId(), user.getUsername(), user.getRealName(), user.getPhone(),
                user.getRoleCode(), roleNames.getOrDefault(user.getRoleCode(), user.getRoleCode()),
                user.getDeptId(), user.getDeptId() == null ? null : deptNames.get(user.getDeptId()),
                user.getSupplierId(), user.getSupplierId() == null ? null : supplierNames.get(user.getSupplierId()),
                user.getStoreNo(), user.getStatus(), user.getLastLoginAt(), user.getCreatedAt())).toList();
        return new PageResult<>(result.getTotal(), rows);
    }

    public UserOptions options() {
        List<UserOptions.RoleOption> roles = roleMapper.selectList(Wrappers.<SysRole>lambdaQuery()
                        .eq(SysRole::getStatus, "enabled")
                        .orderByAsc(SysRole::getSort))
                .stream().map(role -> new UserOptions.RoleOption(role.getId(), role.getRoleCode(),
                        role.getRoleName(), role.getDataScope())).toList();
        return new UserOptions(roles, deptService.tree(), userMapper.selectSupplierOptions(),
                userMapper.selectStoreOptions());
    }

    @Transactional
    public Long create(UserSaveRequest request) {
        String username = request.getUsername().trim();
        if (userMapper.countByUsernameIncludeDeleted(username, -1L) > 0) {
            throw new BizException(ErrorCode.CONFLICT, "登录账号已存在");
        }
        checkPassword(request.getPassword());
        checkRole(request.getRoleCode());
        checkDept(request.getDeptId());
        checkScope(request);

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        applyFields(user, request);
        userMapper.insert(user);
        return user.getId();
    }

    public void update(Long id, UserSaveRequest request, LoginUser current) {
        SysUser user = requireUser(id);
        if (Objects.equals(user.getId(), current.getId())
                && !Objects.equals(user.getRoleCode(), request.getRoleCode())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "不能修改自己的角色");
        }
        checkRole(request.getRoleCode());
        checkDept(request.getDeptId());
        checkScope(request);
        applyFields(user, request);
        userMapper.updateById(user);
    }

    public void updateStatus(Long id, String status, LoginUser current) {
        SysUser user = requireUser(id);
        if (!STATUS.contains(status)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "用户状态不合法");
        }
        if (Objects.equals(id, current.getId()) && "disabled".equals(status)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "不能停用当前登录账号");
        }
        if (ADMIN_USERNAME.equals(user.getUsername()) && "disabled".equals(status)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "初始管理员账号不可停用");
        }
        user.setStatus(status);
        userMapper.updateById(user);
    }

    public void resetPassword(Long id, String password) {
        requireUser(id);
        checkPassword(password);
        SysUser user = new SysUser();
        user.setId(id);
        user.setPasswordHash(passwordEncoder.encode(password));
        userMapper.updateById(user);
    }

    @Transactional
    public void delete(Long id, LoginUser current) {
        SysUser user = requireUser(id);
        if (Objects.equals(id, current.getId())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "不能删除当前登录账号");
        }
        if (ADMIN_USERNAME.equals(user.getUsername())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "初始管理员账号不可删除");
        }
        userMapper.deleteById(id);
    }

    private void applyFields(SysUser user, UserSaveRequest request) {
        user.setRealName(request.getRealName().trim());
        user.setPhone(trimToNull(request.getPhone()));
        user.setRoleCode(request.getRoleCode());
        user.setDeptId(request.getDeptId());
        if (SCOPED_ROLES.contains(request.getRoleCode())) {
            user.setSupplierId(request.getSupplierId());
            user.setStoreNo("store".equals(request.getRoleCode()) ? trimToNull(request.getStoreNo()) : null);
        } else {
            user.setSupplierId(null);
            user.setStoreNo(null);
        }
        String status = StringUtils.hasText(request.getStatus()) ? request.getStatus() : "enabled";
        if (!STATUS.contains(status)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "用户状态不合法");
        }
        user.setStatus(status);
        user.setRemark(trimToNull(request.getRemark()));
    }

    private void checkRole(String roleCode) {
        if (roleMapper.selectCount(Wrappers.<SysRole>lambdaQuery()
                .eq(SysRole::getRoleCode, roleCode).eq(SysRole::getStatus, "enabled")) == 0) {
            throw new BizException(ErrorCode.BAD_REQUEST, "角色不存在或已停用");
        }
    }

    private void checkDept(Long deptId) {
        if (deptId == null) {
            return;
        }
        SysDept dept = deptMapper.selectById(deptId);
        if (dept == null || Objects.equals(dept.getDeleted(), 1)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "部门不存在");
        }
    }

    private void checkScope(UserSaveRequest request) {
        if (("supplier".equals(request.getRoleCode()) || "factory".equals(request.getRoleCode()))
                && request.getSupplierId() == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "供应商/工厂账号必须关联供应商");
        }
        if ("store".equals(request.getRoleCode()) && !StringUtils.hasText(request.getStoreNo())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "门店账号必须关联门店");
        }
    }

    private void checkPassword(String password) {
        if (!StringUtils.hasText(password) || password.length() < 8 || password.length() > 32) {
            throw new BizException(ErrorCode.BAD_REQUEST, "密码长度需为 8-32 位");
        }
    }

    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }

    private SysUser requireUser(Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        return user;
    }
}
