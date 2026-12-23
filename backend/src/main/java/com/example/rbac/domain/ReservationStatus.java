package com.example.rbac.domain;

import java.util.Map;
import java.util.Set;

/**
 * 预约单状态机：非法状态跳转会被后端拒绝（抛出业务异常）。
 *
 * PENDING（待审批） -> APPROVED（已通过） / REJECTED（已驳回） / CANCELLED（已取消）
 * APPROVED（已通过） -> COMPLETED（已完成） / CANCELLED（已取消）
 */
public enum ReservationStatus {

    PENDING,
    APPROVED,
    REJECTED,
    COMPLETED,
    CANCELLED;

    private static final Map<ReservationStatus, Set<ReservationStatus>> ALLOWED = Map.of(
            PENDING, Set.of(APPROVED, REJECTED, CANCELLED),
            APPROVED, Set.of(COMPLETED, CANCELLED)
    );

    public boolean canTransitionTo(ReservationStatus target) {
        return ALLOWED.getOrDefault(this, Set.of()).contains(target);
    }

    public static ReservationStatus of(String value) {
        return ReservationStatus.valueOf(value);
    }
}
