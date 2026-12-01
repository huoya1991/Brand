package com.lxj.brandcollateral.auth;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.lxj.brandcollateral.auth.dto.LoginRequest;
import com.lxj.brandcollateral.auth.dto.LoginResponse;
import com.lxj.brandcollateral.auth.dto.UserInfo;
import com.lxj.brandcollateral.common.api.ErrorCode;
import com.lxj.brandcollateral.common.exception.BizException;
import com.lxj.brandcollateral.security.JwtService;
import com.lxj.brandcollateral.security.LoginUser;
import com.lxj.brandcollateral.system.entity.SysRole;
import com.lxj.brandcollateral.system.entity.SysUser;
import com.lxj.brandcollateral.system.mapper.SysUserMapper;
import com.lxj.brandcollateral.system.service.PermissionService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AuthService {

    private final SysUserMapper userMapper;
    private final PermissionService permissionService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(SysUserMapper userMapper, PermissionService permissionService,
                       PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userMapper = userMapper;
        this.permissionService = permissionService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public LoginResponse login(LoginRequest request) {
        SysUser user = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getUsername, request.username())
                .eq(SysUser::getStatus, "enabled"));
        // 账号不存在与密码错误返回同一提示，避免账号枚举
        if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BizException(ErrorCode.UNAUTHORIZED, "账号或密码错误");
        }
        SysRole role = permissionService.roleOf(user.getRoleCode());
        if (role == null) {
            throw new BizException(ErrorCode.FORBIDDEN, "账号角色未启用，请联系管理员");
        }
        List<String> perms = permissionService.permsOf(role);

        LoginUser loginUser = new LoginUser();
        loginUser.setId(user.getId());
        loginUser.setUsername(user.getUsername());
        loginUser.setRealName(user.getRealName());
        loginUser.setRoleCode(role.getRoleCode());
        loginUser.setRoleName(role.getRoleName());
        loginUser.setDataScope(role.getDataScope());
        loginUser.setSupplierId(user.getSupplierId());
        loginUser.setStoreNo(user.getStoreNo());
        loginUser.setPerms(perms);

        String token = jwtService.generate(loginUser);
        return new LoginResponse(token, "Bearer", jwtService.expireSeconds(), toUserInfo(loginUser));
    }

    public UserInfo toUserInfo(LoginUser loginUser) {
        return new UserInfo(loginUser.getId(), loginUser.getUsername(), loginUser.getRealName(),
                loginUser.getRoleCode(), loginUser.getRoleName(), loginUser.getDataScope(),
                loginUser.getSupplierId(), loginUser.getStoreNo(), loginUser.getPerms());
    }
}
