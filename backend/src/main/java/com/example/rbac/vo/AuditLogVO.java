package com.example.rbac.vo;

import com.example.rbac.domain.AuditLog;

import java.time.LocalDateTime;

/**
 * 审计日志返回对象。
 */
public record AuditLogVO(
        Long id,
        Long userId,
        String username,
        String action,
        String targetType,
        Long targetId,
        String detail,
        LocalDateTime createdAt
) {

    public static AuditLogVO from(AuditLog log) {
        return new AuditLogVO(log.getId(), log.getUserId(), log.getUsername(), log.getAction(),
                log.getTargetType(), log.getTargetId(), log.getDetail(), log.getCreatedAt());
    }
}
