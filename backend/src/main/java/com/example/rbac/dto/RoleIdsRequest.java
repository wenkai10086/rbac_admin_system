package com.example.rbac.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * 给用户分配角色请求（全量覆盖）。
 */
public record RoleIdsRequest(
        @NotNull(message = "roleIds 不能为空") List<Long> roleIds
) {
}
