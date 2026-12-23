package com.example.rbac.service.impl;

import com.example.rbac.common.BusinessException;
import com.example.rbac.common.ErrorCode;
import com.example.rbac.common.PageResult;
import com.example.rbac.common.PageUtils;
import com.example.rbac.domain.Asset;
import com.example.rbac.domain.Role;
import com.example.rbac.domain.User;
import com.example.rbac.dto.UserCreateRequest;
import com.example.rbac.dto.UserUpdateRequest;
import com.example.rbac.repository.AssetRepository;
import com.example.rbac.repository.ReservationRepository;
import com.example.rbac.repository.RoleRepository;
import com.example.rbac.repository.UserRepository;
import com.example.rbac.security.SecurityUtils;
import com.example.rbac.service.AuditLogService;
import com.example.rbac.service.UserService;
import com.example.rbac.vo.UserVO;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class UserServiceImpl implements UserService {

    private static final String DEFAULT_ROLE_CODE = "EMPLOYEE";
    private static final String SUPER_ADMIN_CODE = "SUPER_ADMIN";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final ReservationRepository reservationRepository;
    private final AssetRepository assetRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    public UserServiceImpl(UserRepository userRepository,
                           RoleRepository roleRepository,
                           ReservationRepository reservationRepository,
                           AssetRepository assetRepository,
                           PasswordEncoder passwordEncoder,
                           AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.reservationRepository = reservationRepository;
        this.assetRepository = assetRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditLogService = auditLogService;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<UserVO> page(String keyword, String status, Long roleId, int page, int size) {
        Specification<User> specification = (root, query, cb) -> {
            query.distinct(true);
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(keyword)) {
                String like = "%" + keyword.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("username")), like),
                        cb.like(cb.lower(root.get("nickname")), like),
                        cb.like(cb.lower(root.get("email")), like)));
            }
            if (StringUtils.hasText(status)) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (roleId != null) {
                predicates.add(cb.equal(root.join("roles", JoinType.INNER).get("id"), roleId));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<User> result = userRepository.findAll(specification, PageUtils.of(page, size, Sort.by("id")));
        return PageResult.of(result, UserVO::from);
    }

    @Override
    @Transactional(readOnly = true)
    public UserVO get(Long id) {
        return UserVO.from(findUser(id));
    }

    @Override
    @Transactional
    public UserVO create(UserCreateRequest request) {
        String username = request.username().trim();
        String email = request.email().trim();
        if (userRepository.existsByUsername(username)) {
            throw new BusinessException(ErrorCode.CONFLICT, "用户名已存在");
        }
        if (userRepository.existsByEmail(email)) {
            throw new BusinessException(ErrorCode.CONFLICT, "邮箱已被注册");
        }
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setNickname(StringUtils.hasText(request.nickname()) ? request.nickname().trim() : username);
        user.setStatus(StringUtils.hasText(request.status()) ? request.status() : "ENABLED");
        user.setRoles(resolveRoles(request.roleIds(), true));
        User saved = userRepository.save(user);
        auditLogService.record("user:create", "USER", saved.getId(), "创建用户 " + saved.getUsername());
        return UserVO.from(saved);
    }

    @Override
    @Transactional
    public UserVO update(Long id, UserUpdateRequest request) {
        User user = findUser(id);
        if (StringUtils.hasText(request.email()) && !request.email().trim().equalsIgnoreCase(user.getEmail())) {
            if (userRepository.existsByEmailAndIdNot(request.email().trim(), id)) {
                throw new BusinessException(ErrorCode.CONFLICT, "邮箱已被注册");
            }
            user.setEmail(request.email().trim());
        }
        if (request.nickname() != null) {
            user.setNickname(request.nickname().trim());
        }
        if (StringUtils.hasText(request.password())) {
            user.setPasswordHash(passwordEncoder.encode(request.password()));
        }
        if (StringUtils.hasText(request.status())) {
            applyStatus(user, request.status());
        }
        if (request.roleIds() != null) {
            if (SecurityUtils.requireUserId().equals(id)) {
                throw new BusinessException(ErrorCode.FORBIDDEN, "不能修改自己的角色，请由其他管理员操作");
            }
            Set<Role> newRoles = resolveRoles(request.roleIds(), true);
            checkSuperAdminRemaining(user, newRoles);
            user.setRoles(newRoles);
        }
        User saved = userRepository.save(user);
        auditLogService.record("user:update", "USER", saved.getId(), "更新用户 " + saved.getUsername());
        return UserVO.from(saved);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        User user = findUser(id);
        if (SecurityUtils.requireUserId().equals(id)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "不能删除当前登录账号");
        }
        if (hasSuperAdmin(user) && userRepository.countByRoleCode(SUPER_ADMIN_CODE) <= 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "系统必须保留至少一个超级管理员");
        }
        if (reservationRepository.countByApplicantId(id) > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "该用户存在预约记录，无法删除");
        }
        if (assetRepository.countByOwnerId(id) > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "该用户存在设备数据，无法删除");
        }
        userRepository.delete(user);
        auditLogService.record("user:delete", "USER", id, "删除用户 " + user.getUsername());
    }

    @Override
    @Transactional
    public void updateStatus(Long id, String status) {
        User user = findUser(id);
        applyStatus(user, status);
        userRepository.save(user);
        auditLogService.record("user:status", "USER", id,
                "修改用户 " + user.getUsername() + " 状态为 " + status);
    }

    @Override
    @Transactional
    public void assignRoles(Long id, List<Long> roleIds) {
        User user = findUser(id);
        if (SecurityUtils.requireUserId().equals(id)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "不能修改自己的角色，请由其他管理员操作");
        }
        Set<Role> newRoles = resolveRoles(roleIds, true);
        checkSuperAdminRemaining(user, newRoles);
        user.setRoles(newRoles);
        userRepository.save(user);
        auditLogService.record("user:assign-role", "USER", id, "为用户 " + user.getUsername() + " 重新分配角色");
    }

    private User findUser(Long id) {
        return userRepository.findWithRolesAndPermissionsById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "用户不存在"));
    }

    private void applyStatus(User user, String status) {
        if (!"ENABLED".equals(status) && !"DISABLED".equals(status)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "状态只能是 ENABLED 或 DISABLED");
        }
        if ("DISABLED".equals(status)) {
            if (SecurityUtils.requireUserId().equals(user.getId())) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "不能禁用当前登录账号");
            }
            if (hasSuperAdmin(user) && userRepository.countByRoleCode(SUPER_ADMIN_CODE) <= 1) {
                throw new BusinessException(ErrorCode.CONFLICT, "系统必须保留至少一个可用的超级管理员");
            }
        }
        user.setStatus(status);
    }

    private Set<Role> resolveRoles(List<Long> roleIds, boolean requireAtLeastOne) {
        Set<Role> roles = new LinkedHashSet<>();
        if (roleIds != null && !roleIds.isEmpty()) {
            roles.addAll(roleRepository.findAllById(roleIds));
            if (roles.size() != roleIds.stream().distinct().count()) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "存在不合法的角色 ID");
            }
        }
        if (roles.isEmpty() && requireAtLeastOne) {
            roles.add(roleRepository.findByCode(DEFAULT_ROLE_CODE)
                    .orElseThrow(() -> new BusinessException(ErrorCode.INTERNAL_ERROR, "默认角色未初始化")));
        }
        return roles;
    }

    private boolean hasSuperAdmin(User user) {
        return user.getRoles().stream().anyMatch(role -> SUPER_ADMIN_CODE.equals(role.getCode()));
    }

    private void checkSuperAdminRemaining(User user, Set<Role> newRoles) {
        boolean wasSuperAdmin = hasSuperAdmin(user);
        boolean willBeSuperAdmin = newRoles.stream().anyMatch(role -> SUPER_ADMIN_CODE.equals(role.getCode()));
        if (wasSuperAdmin && !willBeSuperAdmin && userRepository.countByRoleCode(SUPER_ADMIN_CODE) <= 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "系统必须保留至少一个超级管理员");
        }
    }
}
