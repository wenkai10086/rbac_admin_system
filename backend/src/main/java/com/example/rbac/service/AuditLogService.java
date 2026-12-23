package com.example.rbac.service;

import com.example.rbac.common.PageResult;
import com.example.rbac.vo.AuditLogVO;

/**
 * 审计日志服务。
 */
public interface AuditLogService {

    void record(String action, String targetType, Long targetId, String detail);

    PageResult<AuditLogVO> page(String keyword, String action, int page, int size);
}
