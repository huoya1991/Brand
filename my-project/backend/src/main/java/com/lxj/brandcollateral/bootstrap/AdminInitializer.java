package com.lxj.brandcollateral.bootstrap;

import com.lxj.brandcollateral.system.entity.SysUser;
import com.lxj.brandcollateral.system.mapper.SysUserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 首次启动时创建管理员，避免在 SQL 中硬编码密码哈希。
 */
@Component
public class AdminInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInitializer.class);

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final String username;
    private final String password;

    public AdminInitializer(SysUserMapper userMapper, PasswordEncoder passwordEncoder,
                            @Value("${app.init.admin.username}") String username,
                            @Value("${app.init.admin.password}") String password) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.username = username;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        Long count = userMapper.selectCount(null);
        if (count != null && count > 0) {
            return;
        }
        SysUser admin = new SysUser();
        admin.setUsername(username);
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setRealName("系统管理员");
        admin.setRoleCode("admin");
        admin.setStatus("enabled");
        admin.setDeleted(0);
        userMapper.insert(admin);
        log.warn("已创建初始管理员账号 [{}]，请首次登录后立即修改密码，并通过 INIT_ADMIN_PASSWORD 环境变量管理初始密码", username);
    }
}
