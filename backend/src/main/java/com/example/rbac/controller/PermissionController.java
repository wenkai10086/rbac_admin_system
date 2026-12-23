package com.example.rbac.controller;

import com.example.rbac.common.ApiResponse;
import com.example.rbac.service.PermissionService;
import com.example.rbac.vo.PermissionVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 权限查询接口。
 */
@RestController
@RequestMapping("/api/permissions")
@Tag(name = "权限管理", description = "权限字典查询")
public class PermissionController {

    private final PermissionService permissionService;

    public PermissionController(PermissionService permissionService) {
        this.permissionService = permissionService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('permission:list')")
    @Operation(summary = "全部权限列表", description = "按分组返回，供角色分配权限时勾选")
    public ApiResponse<List<PermissionVO>> list() {
        return ApiResponse.success(permissionService.listAll());
    }
}
