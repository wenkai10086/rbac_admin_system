package com.example.rbac.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * 给角色分配权限请求（全量覆盖）。
 */
public record PermissionIdsRequest(
        @NotNull(message = "permissionIds 不能为空") List<Long> permissionIds
) {
}
