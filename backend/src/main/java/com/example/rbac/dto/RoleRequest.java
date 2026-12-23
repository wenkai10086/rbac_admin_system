package com.example.rbac.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 角色新增 / 修改请求。
 */
public record RoleRequest(
        @NotBlank(message = "角色编码不能为空")
        @Pattern(regexp = "^[A-Z][A-Z0-9_]{1,29}$", message = "角色编码需为大写字母、数字或下划线，2-30 位")
        String code,

        @NotBlank(message = "角色名称不能为空")
        @Size(max = 50, message = "角色名称长度不能超过 50")
        String name,

        @Size(max = 200, message = "角色描述长度不能超过 200")
        String description
) {
}
