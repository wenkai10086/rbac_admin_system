package com.example.rbac.service.impl;

import com.example.rbac.repository.PermissionRepository;
import com.example.rbac.service.PermissionService;
import com.example.rbac.vo.PermissionVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PermissionServiceImpl implements PermissionService {

    private final PermissionRepository permissionRepository;

    public PermissionServiceImpl(PermissionRepository permissionRepository) {
        this.permissionRepository = permissionRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PermissionVO> listAll() {
        return permissionRepository.findAllByOrderByGroupNameAscIdAsc().stream()
                .map(PermissionVO::from)
                .toList();
    }
}
