package com.lxj.brandcollateral.security;

import com.lxj.brandcollateral.system.entity.SysRole;
import com.lxj.brandcollateral.system.entity.SysUser;
import com.lxj.brandcollateral.system.mapper.SysUserMapper;
import com.lxj.brandcollateral.system.service.PermissionService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final SysUserMapper userMapper;
    private final PermissionService permissionService;

    public JwtAuthenticationFilter(JwtService jwtService, SysUserMapper userMapper,
                                   PermissionService permissionService) {
        this.jwtService = jwtService;
        this.userMapper = userMapper;
        this.permissionService = permissionService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (StringUtils.hasText(header) && header.startsWith(BEARER_PREFIX)) {
            LoginUser user = jwtService.parse(header.substring(BEARER_PREFIX.length()));
            if (user != null) {
                LoginUser fresh = refresh(user);
                if (fresh != null) {
                    List<SimpleGrantedAuthority> authorities = fresh.getPerms() == null
                            ? List.of()
                            : fresh.getPerms().stream().map(SimpleGrantedAuthority::new).toList();
                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(fresh, null, authorities);
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            }
        }
        chain.doFilter(request, response);
    }

    /**
     * 每次请求实时加载用户与角色权限，角色/按钮权限调整后无需重新登录即可生效；
     * 账号停用、角色停用或删除后，旧 Token 立即失效。
     */
    private LoginUser refresh(LoginUser tokenUser) {
        SysUser dbUser = userMapper.selectById(tokenUser.getId());
        if (dbUser == null || !"enabled".equals(dbUser.getStatus())) {
            return null;
        }
        SysRole role = permissionService.roleOf(dbUser.getRoleCode());
        if (role == null) {
            return null;
        }
        tokenUser.setUsername(dbUser.getUsername());
        tokenUser.setRealName(dbUser.getRealName());
        tokenUser.setRoleCode(role.getRoleCode());
        tokenUser.setRoleName(role.getRoleName());
        tokenUser.setDataScope(role.getDataScope());
        tokenUser.setSupplierId(dbUser.getSupplierId());
        tokenUser.setStoreNo(dbUser.getStoreNo());
        tokenUser.setPerms(permissionService.permsOf(role));
        return tokenUser;
    }
}
