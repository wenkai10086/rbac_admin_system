package com.example.rbac.vo;

import java.util.List;

/**
 * 当前登录用户信息（角色 + 权限），供前端按权限渲染菜单 / 按钮。
 */
public record CurrentUserVO(
        Long id,
        String username,
        String email,
        String nickname,
        List<String> roles,
        List<String> permissions
) {
}
