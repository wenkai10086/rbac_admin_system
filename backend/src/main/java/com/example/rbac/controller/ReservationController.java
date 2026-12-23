package com.example.rbac.controller;

import com.example.rbac.common.ApiResponse;
import com.example.rbac.common.PageResult;
import com.example.rbac.dto.ApprovalRequest;
import com.example.rbac.dto.ReservationCreateRequest;
import com.example.rbac.dto.ReservationUpdateRequest;
import com.example.rbac.service.ReservationService;
import com.example.rbac.vo.ReservationVO;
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
 * 预约单接口：提交 → 审批 → 完成/驳回 的状态流转。
 */
@RestController
@RequestMapping("/api/reservations")
@Tag(name = "预约管理", description = "预约单增删改查与状态流转（待审批→通过/驳回→完成/取消）")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('reservation:list')")
    @Operation(summary = "分页查询预约单", description = "普通用户只能看到自己的预约单；支持关键字、状态、设备筛选")
    public ApiResponse<PageResult<ReservationVO>> page(@RequestParam(defaultValue = "1") int page,
                                                       @RequestParam(defaultValue = "10") int size,
                                                       @RequestParam(required = false) String keyword,
                                                       @RequestParam(required = false) String status,
                                                       @RequestParam(required = false) Long assetId,
                                                       @RequestParam(defaultValue = "false") boolean mineOnly) {
        return ApiResponse.success(reservationService.page(keyword, status, assetId, mineOnly, page, size));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('reservation:read')")
    @Operation(summary = "预约单详情")
    public ApiResponse<ReservationVO> get(@PathVariable Long id) {
        return ApiResponse.success(reservationService.get(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('reservation:create')")
    @Operation(summary = "提交预约单", description = "创建后状态为 PENDING（待审批）")
    public ApiResponse<ReservationVO> create(@Valid @RequestBody ReservationCreateRequest request) {
        return ApiResponse.success("提交成功", reservationService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('reservation:update')")
    @Operation(summary = "修改预约单", description = "只有待审批状态且属于自己时才能修改")
    public ApiResponse<ReservationVO> update(@PathVariable Long id,
                                             @Valid @RequestBody ReservationUpdateRequest request) {
        return ApiResponse.success("更新成功", reservationService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('reservation:delete')")
    @Operation(summary = "删除预约单", description = "只有待审批 / 已驳回 / 已取消的预约单可以删除")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        reservationService.delete(id);
        return ApiResponse.success("删除成功", null);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('reservation:approve')")
    @Operation(summary = "审批通过", description = "PENDING → APPROVED，同时把设备置为使用中")
    public ApiResponse<ReservationVO> approve(@PathVariable Long id,
                                              @Valid @RequestBody(required = false) ApprovalRequest request) {
        return ApiResponse.success("已通过", reservationService.approve(id, remarkOf(request)));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('reservation:reject')")
    @Operation(summary = "审批驳回", description = "PENDING → REJECTED")
    public ApiResponse<ReservationVO> reject(@PathVariable Long id,
                                             @Valid @RequestBody(required = false) ApprovalRequest request) {
        return ApiResponse.success("已驳回", reservationService.reject(id, remarkOf(request)));
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasAuthority('reservation:complete')")
    @Operation(summary = "完成预约", description = "APPROVED → COMPLETED，同时把设备置为空闲")
    public ApiResponse<ReservationVO> complete(@PathVariable Long id) {
        return ApiResponse.success("已完成", reservationService.complete(id));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('reservation:cancel')")
    @Operation(summary = "取消预约", description = "PENDING / APPROVED → CANCELLED，只能取消自己的预约单")
    public ApiResponse<ReservationVO> cancel(@PathVariable Long id) {
        return ApiResponse.success("已取消", reservationService.cancel(id));
    }

    private String remarkOf(ApprovalRequest request) {
        return request == null ? null : request.remark();
    }
}
