package com.example.rbac.controller;

import com.example.rbac.common.ApiResponse;
import com.example.rbac.common.PageResult;
import com.example.rbac.service.AuditLogService;
import com.example.rbac.vo.AuditLogVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 审计日志查询接口。
 */
@RestController
@RequestMapping("/api/audit-logs")
@Tag(name = "审计日志", description = "关键操作审计记录查询")
public class AuditLogController {

    private final AuditLogService auditLogService;

    public AuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('audit:list')")
    @Operation(summary = "分页查询审计日志", description = "支持关键字（操作人 / 详情）与动作筛选")
    public ApiResponse<PageResult<AuditLogVO>> page(@RequestParam(defaultValue = "1") int page,
                                                    @RequestParam(defaultValue = "10") int size,
                                                    @RequestParam(required = false) String keyword,
                                                    @RequestParam(required = false) String action) {
        return ApiResponse.success(auditLogService.page(keyword, action, page, size));
    }
}
