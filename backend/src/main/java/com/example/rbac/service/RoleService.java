package com.example.rbac.service;

import com.example.rbac.dto.RoleRequest;
import com.example.rbac.vo.RoleVO;

import java.util.List;

/**
 * 角色管理服务。
 */
public interface RoleService {

    List<RoleVO> listAll();

    RoleVO get(Long id);

    RoleVO create(RoleRequest request);

    RoleVO update(Long id, RoleRequest request);

    void delete(Long id);

    RoleVO assignPermissions(Long id, List<Long> permissionIds);
}
