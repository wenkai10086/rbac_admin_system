package com.example.rbac.security;

import com.example.rbac.domain.Permission;
import com.example.rbac.domain.Role;
import com.example.rbac.domain.User;
import com.example.rbac.repository.UserRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 按用户 ID 从数据库实时加载角色与权限（刷新即生效的关键实现）。
 */
@Component
public class UserPrincipalLoader {

    private final UserRepository userRepository;

    public UserPrincipalLoader(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public Optional<UserPrincipal> load(Long userId) {
        return userRepository.findWithRolesAndPermissionsById(userId)
                .filter(user -> "ENABLED".equals(user.getStatus()))
                .map(this::toPrincipal);
    }

    private UserPrincipal toPrincipal(User user) {
        Set<String> roles = user.getRoles().stream()
                .map(Role::getCode)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Set<String> permissions = user.getRoles().stream()
                .flatMap(role -> role.getPermissions().stream())
                .map(Permission::getCode)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        return new UserPrincipal(user.getId(), user.getUsername(), user.getNickname(), roles, permissions);
    }
}
