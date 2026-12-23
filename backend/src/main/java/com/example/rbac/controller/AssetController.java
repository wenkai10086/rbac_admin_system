package com.example.rbac.controller;

import com.example.rbac.common.ApiResponse;
import com.example.rbac.common.PageResult;
import com.example.rbac.dto.AssetRequest;
import com.example.rbac.service.AssetService;
import com.example.rbac.vo.AssetVO;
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

import java.util.List;

/**
 * 设备（资产）接口：完整的增删改查，普通用户只能修改/删除自己创建的设备。
 */
@RestController
@RequestMapping("/api/assets")
@Tag(name = "设备管理", description = "设备增删改查、分页搜索、数据归属校验")
public class AssetController {

    private final AssetService assetService;

    public AssetController(AssetService assetService) {
        this.assetService = assetService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('asset:list')")
    @Operation(summary = "分页查询设备", description = "支持关键字、状态、分类、归属人筛选")
    public ApiResponse<PageResult<AssetVO>> page(@RequestParam(defaultValue = "1") int page,
                                                 @RequestParam(defaultValue = "10") int size,
                                                 @RequestParam(required = false) String keyword,
                                                 @RequestParam(required = false) String status,
                                                 @RequestParam(required = false) String category,
                                                 @RequestParam(required = false) Long ownerId) {
        return ApiResponse.success(assetService.page(keyword, status, category, ownerId, page, size));
    }

    @GetMapping("/options")
    @PreAuthorize("hasAuthority('asset:list')")
    @Operation(summary = "可预约设备下拉列表")
    public ApiResponse<List<AssetVO>> options() {
        return ApiResponse.success(assetService.options());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('asset:read')")
    @Operation(summary = "设备详情")
    public ApiResponse<AssetVO> get(@PathVariable Long id) {
        return ApiResponse.success(assetService.get(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('asset:create')")
    @Operation(summary = "新增设备", description = "设备归属人自动设置为当前登录用户")
    public ApiResponse<AssetVO> create(@Valid @RequestBody AssetRequest request) {
        return ApiResponse.success("新增成功", assetService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('asset:update')")
    @Operation(summary = "更新设备", description = "只能修改自己的设备，除非拥有 asset:manage-all")
    public ApiResponse<AssetVO> update(@PathVariable Long id, @Valid @RequestBody AssetRequest request) {
        return ApiResponse.success("更新成功", assetService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('asset:delete')")
    @Operation(summary = "删除设备", description = "只能删除自己的设备，除非拥有 asset:manage-all")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        assetService.delete(id);
        return ApiResponse.success("删除成功", null);
    }
}
