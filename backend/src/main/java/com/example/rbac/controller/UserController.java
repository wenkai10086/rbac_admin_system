package com.example.rbac.controller;

import com.example.rbac.common.ApiResponse;
import com.example.rbac.common.PageResult;
import com.example.rbac.dto.RoleIdsRequest;
import com.example.rbac.dto.UserCreateRequest;
import com.example.rbac.dto.UserStatusRequest;
import com.example.rbac.dto.UserUpdateRequest;
import com.example.rbac.service.UserService;
import com.example.rbac.vo.UserVO;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户管理接口（需要对应权限，无权限返回 403）。
 */
@RestController
@RequestMapping("/api/users")
@Tag(name = "用户管理", description = "用户的增删改查、启用/禁用、分配角色")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('user:list')")
    @Operation(summary = "分页查询用户", description = "支持关键字（用户名/昵称/邮箱）、状态、角色筛选")
    public ApiResponse<PageResult<UserVO>> page(@RequestParam(defaultValue = "1") int page,
                                                @RequestParam(defaultValue = "10") int size,
                                                @RequestParam(required = false) String keyword,
                                                @RequestParam(required = false) String status,
                                                @RequestParam(required = false) Long roleId) {
        return ApiResponse.success(userService.page(keyword, status, roleId, page, size));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('user:list')")
    @Operation(summary = "查询用户详情")
    public ApiResponse<UserVO> get(@PathVariable Long id) {
        return ApiResponse.success(userService.get(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('user:create')")
    @Operation(summary = "创建用户")
    public ApiResponse<UserVO> create(@Valid @RequestBody UserCreateRequest request) {
        return ApiResponse.success("创建成功", userService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('user:update')")
    @Operation(summary = "更新用户", description = "password 为空表示不修改密码")
    public ApiResponse<UserVO> update(@PathVariable Long id, @Valid @RequestBody UserUpdateRequest request) {
        return ApiResponse.success("更新成功", userService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('user:delete')")
    @Operation(summary = "删除用户")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        userService.delete(id);
        return ApiResponse.success("删除成功", null);
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAuthority('user:toggle-status')")
    @Operation(summary = "启用 / 禁用用户")
    public ApiResponse<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody UserStatusRequest request) {
        userService.updateStatus(id, request.status());
        return ApiResponse.success("状态已更新", null);
    }

    @PutMapping("/{id}/roles")
    @PreAuthorize("hasAuthority('user:assign-role')")
    @Operation(summary = "为用户分配角色", description = "全量覆盖，支持一个用户多个角色")
    public ApiResponse<Void> assignRoles(@PathVariable Long id, @Valid @RequestBody RoleIdsRequest request) {
        userService.assignRoles(id, request.roleIds());
        return ApiResponse.success("角色已更新", null);
    }
}
