package com.example.rbac.repository;

import com.example.rbac.domain.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation, Long>, JpaSpecificationExecutor<Reservation> {

    @Query("select r from Reservation r join fetch r.asset a join fetch a.owner join fetch r.applicant "
            + "left join fetch r.approver where r.id = :id")
    Optional<Reservation> findDetailById(@Param("id") Long id);

    /**
     * 同一设备在 [startTime, endTime) 区间内是否已存在待审批/已通过的预约（时间冲突校验）。
     */
    @Query("select count(r) from Reservation r where r.asset.id = :assetId "
            + "and r.status in ('PENDING', 'APPROVED') "
            + "and r.startTime < :endTime and r.endTime > :startTime "
            + "and r.id <> :excludeId")
    long countOverlap(@Param("assetId") Long assetId,
                      @Param("startTime") LocalDateTime startTime,
                      @Param("endTime") LocalDateTime endTime,
                      @Param("excludeId") Long excludeId);

    long countByApplicantId(Long applicantId);

    long countByAssetId(Long assetId);
}
