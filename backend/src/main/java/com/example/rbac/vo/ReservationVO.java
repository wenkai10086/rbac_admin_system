package com.example.rbac.vo;

import com.example.rbac.domain.Reservation;

import java.time.LocalDateTime;

/**
 * 预约单返回对象。
 */
public record ReservationVO(
        Long id,
        Long assetId,
        String assetCode,
        String assetName,
        Long applicantId,
        String applicantName,
        String purpose,
        LocalDateTime startTime,
        LocalDateTime endTime,
        String status,
        Long approverId,
        String approverName,
        String approveRemark,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    public static ReservationVO from(Reservation reservation) {
        String approverName = reservation.getApprover() == null ? null
                : (reservation.getApprover().getNickname() == null
                ? reservation.getApprover().getUsername() : reservation.getApprover().getNickname());
        return new ReservationVO(
                reservation.getId(),
                reservation.getAsset().getId(),
                reservation.getAsset().getCode(),
                reservation.getAsset().getName(),
                reservation.getApplicant().getId(),
                displayName(reservation.getApplicant().getNickname(), reservation.getApplicant().getUsername()),
                reservation.getPurpose(),
                reservation.getStartTime(),
                reservation.getEndTime(),
                reservation.getStatus(),
                reservation.getApprover() == null ? null : reservation.getApprover().getId(),
                approverName,
                reservation.getApproveRemark(),
                reservation.getCreatedAt(),
                reservation.getUpdatedAt());
    }

    private static String displayName(String nickname, String username) {
        return nickname == null || nickname.isBlank() ? username : nickname;
    }
}
