package com.example.rbac.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 登录请求：account 可以是用户名或邮箱。
 */
public record LoginRequest(
        @NotBlank(message = "用户名不能为空") String account,
        @NotBlank(message = "密码不能为空") String password
) {
}
