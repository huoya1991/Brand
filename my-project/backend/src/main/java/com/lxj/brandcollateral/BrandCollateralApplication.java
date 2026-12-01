package com.lxj.brandcollateral;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

// 排除默认内存用户，认证统一走 JWT
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
@MapperScan("com.lxj.brandcollateral.**.mapper")
public class BrandCollateralApplication {

    public static void main(String[] args) {
        SpringApplication.run(BrandCollateralApplication.class, args);
    }
}
