package com.example.rbac.vo;

import com.example.rbac.domain.Permission;

/**
 * 权限返回对象。
 */
public record PermissionVO(Long id, String code, String name, String groupName, String description) {

    public static PermissionVO from(Permission permission) {
        return new PermissionVO(permission.getId(), permission.getCode(), permission.getName(),
                permission.getGroupName(), permission.getDescription());
    }
}
