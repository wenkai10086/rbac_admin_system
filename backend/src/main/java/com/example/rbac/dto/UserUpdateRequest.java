package com.example.rbac.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 管理员更新用户请求。password 为空表示不修改密码。
 */
public record UserUpdateRequest(
        @Email(message = "邮箱格式不正确")
        @Size(max = 100, message = "邮箱长度不能超过 100")
        String email,

        @Size(max = 50, message = "昵称长度不能超过 50")
        String nickname,

        @Pattern(regexp = "ENABLED|DISABLED", message = "状态只能是 ENABLED 或 DISABLED")
        String status,

        @Pattern(regexp = "^$|^(?=.*[A-Za-z])(?=.*\\d).{6,32}$",
                message = "密码长度需为 6-32 位，且同时包含字母和数字")
        String password,

        List<Long> roleIds
) {
}
