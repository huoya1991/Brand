package com.lxj.brandcollateral.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;

@Component
public class JwtService {

    private final JwtProperties properties;
    private final SecretKey key;

    public JwtService(JwtProperties properties) {
        this.properties = properties;
        this.key = Keys.hmacShaKeyFor(properties.getSecret().getBytes(StandardCharsets.UTF_8));
    }

    public String generate(LoginUser user) {
        Instant now = Instant.now();
        Instant expireAt = now.plusSeconds(properties.getExpireMinutes() * 60);
        return Jwts.builder()
                .subject(String.valueOf(user.getId()))
                .claim("username", user.getUsername())
                .claim("realName", user.getRealName())
                .claim("roleCode", user.getRoleCode())
                .claim("roleName", user.getRoleName())
                .claim("dataScope", user.getDataScope())
                .claim("supplierId", user.getSupplierId())
                .claim("storeNo", user.getStoreNo())
                .claim("perms", user.getPerms())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expireAt))
                .signWith(key)
                .compact();
    }

    public long expireSeconds() {
        return properties.getExpireMinutes() * 60;
    }

    /**
     * 解析失败（过期、篡改、格式错误）统一返回 null，由过滤器交给 401 处理。
     */
    @SuppressWarnings("unchecked")
    public LoginUser parse(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            LoginUser user = new LoginUser();
            user.setId(Long.valueOf(claims.getSubject()));
            user.setUsername(claims.get("username", String.class));
            user.setRealName(claims.get("realName", String.class));
            user.setRoleCode(claims.get("roleCode", String.class));
            user.setRoleName(claims.get("roleName", String.class));
            user.setDataScope(claims.get("dataScope", String.class));
            Number supplierId = claims.get("supplierId", Number.class);
            user.setSupplierId(supplierId == null ? null : supplierId.longValue());
            user.setStoreNo(claims.get("storeNo", String.class));
            user.setPerms((List<String>) claims.get("perms", List.class));
            return user;
        } catch (Exception e) {
            return null;
        }
    }
}
