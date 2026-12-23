package com.example.rbac.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * 登录用户上下文（由数据库实时加载，角色/权限均不写死在代码中）。
 */
public record UserPrincipal(Long id, String username, String nickname,
                            Set<String> roles, Set<String> permissions) {

    public Collection<GrantedAuthority> authorities() {
        List<GrantedAuthority> authorities = new ArrayList<>();
        roles.forEach(role -> authorities.add(new SimpleGrantedAuthority("ROLE_" + role)));
        permissions.forEach(permission -> authorities.add(new SimpleGrantedAuthority(permission)));
        return authorities;
    }

    /**
     * 权限判断完全依据数据库中的权限数据，便于演示「管理员改权限后立即生效」。
     */
    public boolean hasPermission(String permission) {
        return permissions.contains(permission);
    }
}
