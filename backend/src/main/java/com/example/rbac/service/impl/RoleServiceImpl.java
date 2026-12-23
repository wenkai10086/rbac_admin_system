package com.example.rbac.service.impl;

import com.example.rbac.common.BusinessException;
import com.example.rbac.common.ErrorCode;
import com.example.rbac.domain.Permission;
import com.example.rbac.domain.Role;
import com.example.rbac.dto.RoleRequest;
import com.example.rbac.repository.PermissionRepository;
import com.example.rbac.repository.RoleRepository;
import com.example.rbac.repository.UserRepository;
import com.example.rbac.service.AuditLogService;
import com.example.rbac.service.RoleService;
import com.example.rbac.vo.RoleVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class RoleServiceImpl implements RoleService {

    private static final String SUPER_ADMIN_CODE = "SUPER_ADMIN";

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public RoleServiceImpl(RoleRepository roleRepository,
                           PermissionRepository permissionRepository,
                           UserRepository userRepository,
                           AuditLogService auditLogService) {
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoleVO> listAll() {
        return roleRepository.findAllWithPermissions().stream().map(RoleVO::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public RoleVO get(Long id) {
        return RoleVO.from(findRole(id));
    }

    @Override
    @Transactional
    public RoleVO create(RoleRequest request) {
        if (roleRepository.existsByCode(request.code())) {
            throw new BusinessException(ErrorCode.CONFLICT, "角色编码已存在");
        }
        Role role = new Role();
        role.setCode(request.code());
        role.setName(request.name());
        role.setDescription(request.description());
        Role saved = roleRepository.save(role);
        auditLogService.record("role:create", "ROLE", saved.getId(), "创建角色 " + saved.getCode());
        return RoleVO.from(saved);
    }

    @Override
    @Transactional
    public RoleVO update(Long id, RoleRequest request) {
        Role role = findRole(id);
        if (SUPER_ADMIN_CODE.equals(role.getCode()) && !SUPER_ADMIN_CODE.equals(request.code())) {
            throw new BusinessException(ErrorCode.CONFLICT, "内置超级管理员角色编码不允许修改");
        }
        if (roleRepository.existsByCodeAndIdNot(request.code(), id)) {
            throw new BusinessException(ErrorCode.CONFLICT, "角色编码已存在");
        }
        role.setCode(request.code());
        role.setName(request.name());
        role.setDescription(request.description());
        Role saved = roleRepository.save(role);
        auditLogService.record("role:update", "ROLE", id, "更新角色 " + saved.getCode());
        return RoleVO.from(saved);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Role role = findRole(id);
        if (SUPER_ADMIN_CODE.equals(role.getCode())) {
            throw new BusinessException(ErrorCode.CONFLICT, "内置超级管理员角色不允许删除");
        }
        long userCount = userRepository.countByRoles_Id(id);
        if (userCount > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "该角色下仍有 " + userCount + " 个用户，无法删除");
        }
        roleRepository.delete(role);
        auditLogService.record("role:delete", "ROLE", id, "删除角色 " + role.getCode());
    }

    @Override
    @Transactional
    public RoleVO assignPermissions(Long id, List<Long> permissionIds) {
        Role role = findRole(id);
        Set<Permission> permissions = new LinkedHashSet<>(permissionRepository.findAllById(permissionIds));
        if (permissions.size() != permissionIds.stream().distinct().count()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "存在不合法的权限 ID");
        }
        role.setPermissions(permissions);
        Role saved = roleRepository.save(role);
        auditLogService.record("role:assign-permission", "ROLE", id,
                "更新角色 " + role.getCode() + " 的权限，共 " + permissions.size() + " 项");
        return RoleVO.from(saved);
    }

    private Role findRole(Long id) {
        return roleRepository.findWithPermissionsById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "角色不存在"));
    }
}
