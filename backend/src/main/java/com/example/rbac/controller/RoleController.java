package com.example.rbac.controller;

import com.example.rbac.common.ApiResponse;
import com.example.rbac.dto.PermissionIdsRequest;
import com.example.rbac.dto.RoleRequest;
import com.example.rbac.service.RoleService;
import com.example.rbac.vo.RoleVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 角色管理接口。
 */
@RestController
@RequestMapping("/api/roles")
@Tag(name = "角色管理", description = "角色的增删改查与权限分配")
public class RoleController {

    private final RoleService roleService;

    public RoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('role:list', 'user:create', 'user:update', 'user:assign-role')")
    @Operation(summary = "角色列表", description = "含每个角色已分配的权限")
    public ApiResponse<List<RoleVO>> list() {
        return ApiResponse.success(roleService.listAll());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('role:list')")
    @Operation(summary = "角色详情")
    public ApiResponse<RoleVO> get(@PathVariable Long id) {
        return ApiResponse.success(roleService.get(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('role:create')")
    @Operation(summary = "创建角色")
    public ApiResponse<RoleVO> create(@Valid @RequestBody RoleRequest request) {
        return ApiResponse.success("创建成功", roleService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('role:update')")
    @Operation(summary = "更新角色")
    public ApiResponse<RoleVO> update(@PathVariable Long id, @Valid @RequestBody RoleRequest request) {
        return ApiResponse.success("更新成功", roleService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('role:delete')")
    @Operation(summary = "删除角色")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        roleService.delete(id);
        return ApiResponse.success("删除成功", null);
    }

    @PutMapping("/{id}/permissions")
    @PreAuthorize("hasAuthority('role:assign-permission')")
    @Operation(summary = "为角色分配权限", description = "全量覆盖；修改后该角色用户下次请求即按新权限校验")
    public ApiResponse<RoleVO> assignPermissions(@PathVariable Long id,
                                                 @Valid @RequestBody PermissionIdsRequest request) {
        return ApiResponse.success("权限已更新", roleService.assignPermissions(id, request.permissionIds()));
    }
}
