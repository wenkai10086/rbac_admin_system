package com.example.rbac.vo;

import com.example.rbac.domain.Permission;
import com.example.rbac.domain.Role;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/**
 * 角色返回对象（含所拥有的权限列表）。
 */
public record RoleVO(
        Long id,
        String code,
        String name,
        String description,
        List<PermissionVO> permissions,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    public static RoleVO from(Role role) {
        List<PermissionVO> permissions = role.getPermissions().stream()
                .sorted(Comparator.comparing(Permission::getId))
                .map(PermissionVO::from)
                .toList();
        return new RoleVO(role.getId(), role.getCode(), role.getName(), role.getDescription(),
                permissions, role.getCreatedAt(), role.getUpdatedAt());
    }
}
