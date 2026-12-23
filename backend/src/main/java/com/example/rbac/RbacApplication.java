package com.example.rbac;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

/**
 * RBAC 权限管理后台系统启动类。
 *
 * <p>排除 Spring Boot 默认的内存用户自动配置：本项目认证完全由 JWT + 数据库实现。</p>
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class RbacApplication {

    public static void main(String[] args) {
        SpringApplication.run(RbacApplication.class, args);
    }
}
