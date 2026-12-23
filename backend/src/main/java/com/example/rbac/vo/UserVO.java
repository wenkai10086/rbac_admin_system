package com.example.rbac.vo;

import com.example.rbac.domain.Role;
import com.example.rbac.domain.User;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/**
 * 用户返回对象：绝不包含密码字段。
 */
public record UserVO(
        Long id,
        String username,
        String email,
        String nickname,
        String status,
        List<RoleBrief> roles,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    public record RoleBrief(Long id, String code, String name) {
    }

    public static UserVO from(User user) {
        List<RoleBrief> roles = user.getRoles().stream()
                .sorted(Comparator.comparing(Role::getId))
                .map(role -> new RoleBrief(role.getId(), role.getCode(), role.getName()))
                .toList();
        return new UserVO(user.getId(), user.getUsername(), user.getEmail(), user.getNickname(),
                user.getStatus(), roles, user.getCreatedAt(), user.getUpdatedAt());
    }
}
