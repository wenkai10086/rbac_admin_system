package com.example.rbac.service.impl;

import com.example.rbac.common.BusinessException;
import com.example.rbac.common.ErrorCode;
import com.example.rbac.common.PageResult;
import com.example.rbac.common.PageUtils;
import com.example.rbac.domain.Asset;
import com.example.rbac.domain.Reservation;
import com.example.rbac.domain.ReservationStatus;
import com.example.rbac.domain.User;
import com.example.rbac.dto.ReservationCreateRequest;
import com.example.rbac.dto.ReservationUpdateRequest;
import com.example.rbac.repository.AssetRepository;
import com.example.rbac.repository.ReservationRepository;
import com.example.rbac.repository.UserRepository;
import com.example.rbac.security.SecurityUtils;
import com.example.rbac.security.UserPrincipal;
import com.example.rbac.service.AuditLogService;
import com.example.rbac.service.ReservationService;
import com.example.rbac.vo.ReservationVO;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class ReservationServiceImpl implements ReservationService {

    /** 拥有该权限可查看/操作他人的预约单 */
    public static final String MANAGE_ALL_PERMISSION = "reservation:manage-all";

    private static final long NO_EXCLUDE = -1L;

    private final ReservationRepository reservationRepository;
    private final AssetRepository assetRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public ReservationServiceImpl(ReservationRepository reservationRepository,
                                  AssetRepository assetRepository,
                                  UserRepository userRepository,
                                  AuditLogService auditLogService) {
        this.reservationRepository = reservationRepository;
        this.assetRepository = assetRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<ReservationVO> page(String keyword, String status, Long assetId, boolean mineOnly,
                                          int page, int size) {
        UserPrincipal principal = SecurityUtils.requirePrincipal();
        boolean canSeeAll = principal.hasPermission(MANAGE_ALL_PERMISSION) && !mineOnly;
        Specification<Reservation> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(keyword)) {
                String like = "%" + keyword.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("purpose")), like),
                        cb.like(cb.lower(root.get("asset").get("name")), like),
                        cb.like(cb.lower(root.get("asset").get("code")), like)));
            }
            if (StringUtils.hasText(status)) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (assetId != null) {
                predicates.add(cb.equal(root.get("asset").get("id"), assetId));
            }
            if (!canSeeAll) {
                predicates.add(cb.equal(root.get("applicant").get("id"), principal.id()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<Reservation> result = reservationRepository.findAll(specification,
                PageUtils.of(page, size, Sort.by(Sort.Direction.DESC, "id")));
        return PageResult.of(result, ReservationVO::from);
    }

    @Override
    @Transactional(readOnly = true)
    public ReservationVO get(Long id) {
        Reservation reservation = findReservation(id);
        checkVisible(reservation);
        return ReservationVO.from(reservation);
    }

    @Override
    @Transactional
    public ReservationVO create(ReservationCreateRequest request) {
        validateTimeRange(request.startTime(), request.endTime());
        Asset asset = assetRepository.findWithOwnerById(request.assetId())
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "设备不存在"));
        if (!"AVAILABLE".equals(asset.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "该设备当前不可预约");
        }
        checkOverlap(asset.getId(), request.startTime(), request.endTime(), NO_EXCLUDE);
        UserPrincipal principal = SecurityUtils.requirePrincipal();
        User applicant = userRepository.findById(principal.id())
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));

        Reservation reservation = new Reservation();
        reservation.setAsset(asset);
        reservation.setApplicant(applicant);
        reservation.setPurpose(request.purpose().trim());
        reservation.setStartTime(request.startTime());
        reservation.setEndTime(request.endTime());
        reservation.setStatus(ReservationStatus.PENDING.name());
        Reservation saved = reservationRepository.save(reservation);
        auditLogService.record("reservation:create", "RESERVATION", saved.getId(), "提交预约单："
                + asset.getName() + " / " + saved.getPurpose());
        return ReservationVO.from(saved);
    }

    @Override
    @Transactional
    public ReservationVO update(Long id, ReservationUpdateRequest request) {
        Reservation reservation = findReservation(id);
        checkOwner(reservation, "只能修改自己的预约单");
        if (!ReservationStatus.PENDING.name().equals(reservation.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "只有待审批的预约单可以修改");
        }
        validateTimeRange(request.startTime(), request.endTime());
        checkOverlap(reservation.getAsset().getId(), request.startTime(), request.endTime(), id);
        if (StringUtils.hasText(request.purpose())) {
            reservation.setPurpose(request.purpose().trim());
        }
        reservation.setStartTime(request.startTime());
        reservation.setEndTime(request.endTime());
        Reservation saved = reservationRepository.save(reservation);
        auditLogService.record("reservation:update", "RESERVATION", id, "修改预约单：" + saved.getPurpose());
        return ReservationVO.from(saved);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Reservation reservation = findReservation(id);
        checkOwner(reservation, "只能删除自己的预约单");
        if (!List.of(ReservationStatus.PENDING.name(), ReservationStatus.REJECTED.name(),
                ReservationStatus.CANCELLED.name()).contains(reservation.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "当前状态的预约单不允许删除");
        }
        reservationRepository.delete(reservation);
        auditLogService.record("reservation:delete", "RESERVATION", id, "删除预约单：" + reservation.getPurpose());
    }

    @Override
    @Transactional
    public ReservationVO approve(Long id, String remark) {
        Reservation reservation = findReservation(id);
        transition(reservation, ReservationStatus.APPROVED);
        Asset asset = reservation.getAsset();
        if (!"AVAILABLE".equals(asset.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "设备当前不可用，无法通过预约");
        }
        asset.setStatus("IN_USE");
        assetRepository.save(asset);
        fillApprover(reservation, remark);
        Reservation saved = reservationRepository.save(reservation);
        auditLogService.record("reservation:approve", "RESERVATION", id, "通过预约单：" + saved.getPurpose());
        return ReservationVO.from(saved);
    }

    @Override
    @Transactional
    public ReservationVO reject(Long id, String remark) {
        Reservation reservation = findReservation(id);
        transition(reservation, ReservationStatus.REJECTED);
        fillApprover(reservation, remark);
        Reservation saved = reservationRepository.save(reservation);
        auditLogService.record("reservation:reject", "RESERVATION", id, "驳回预约单：" + saved.getPurpose());
        return ReservationVO.from(saved);
    }

    @Override
    @Transactional
    public ReservationVO complete(Long id) {
        Reservation reservation = findReservation(id);
        transition(reservation, ReservationStatus.COMPLETED);
        Asset asset = reservation.getAsset();
        asset.setStatus("AVAILABLE");
        assetRepository.save(asset);
        Reservation saved = reservationRepository.save(reservation);
        auditLogService.record("reservation:complete", "RESERVATION", id, "完成预约单：" + saved.getPurpose());
        return ReservationVO.from(saved);
    }

    @Override
    @Transactional
    public ReservationVO cancel(Long id) {
        Reservation reservation = findReservation(id);
        checkOwner(reservation, "只能取消自己的预约单");
        boolean wasApproved = ReservationStatus.APPROVED.name().equals(reservation.getStatus());
        transition(reservation, ReservationStatus.CANCELLED);
        if (wasApproved) {
            Asset asset = reservation.getAsset();
            asset.setStatus("AVAILABLE");
            assetRepository.save(asset);
        }
        Reservation saved = reservationRepository.save(reservation);
        auditLogService.record("reservation:cancel", "RESERVATION", id, "取消预约单：" + saved.getPurpose());
        return ReservationVO.from(saved);
    }

    /**
     * 状态机统一入口：非法跳转直接抛 409。
     */
    private void transition(Reservation reservation, ReservationStatus target) {
        ReservationStatus current = ReservationStatus.of(reservation.getStatus());
        if (!current.canTransitionTo(target)) {
            throw new BusinessException(ErrorCode.CONFLICT,
                    "非法的状态流转：" + current + " → " + target);
        }
        reservation.setStatus(target.name());
    }

    private void fillApprover(Reservation reservation, String remark) {
        UserPrincipal principal = SecurityUtils.requirePrincipal();
        User approver = userRepository.findById(principal.id())
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
        reservation.setApprover(approver);
        reservation.setApproveRemark(remark);
    }

    private void validateTimeRange(LocalDateTime startTime, LocalDateTime endTime) {
        if (startTime == null || endTime == null || !startTime.isBefore(endTime)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "开始时间必须早于结束时间");
        }
    }

    private void checkOverlap(Long assetId, LocalDateTime startTime, LocalDateTime endTime, Long excludeId) {
        if (reservationRepository.countOverlap(assetId, startTime, endTime, excludeId) > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "该设备在所选时间段内已被预约");
        }
    }

    private Reservation findReservation(Long id) {
        return reservationRepository.findDetailById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "预约单不存在"));
    }

    /**
     * 数据归属校验（防水平越权）：只能操作自己的预约单，除非拥有 reservation:manage-all。
     */
    private void checkOwner(Reservation reservation, String message) {
        UserPrincipal principal = SecurityUtils.requirePrincipal();
        boolean owner = reservation.getApplicant().getId().equals(principal.id());
        if (!owner && !principal.hasPermission(MANAGE_ALL_PERMISSION)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, message);
        }
    }

    private void checkVisible(Reservation reservation) {
        UserPrincipal principal = SecurityUtils.requirePrincipal();
        boolean owner = reservation.getApplicant().getId().equals(principal.id());
        if (!owner && !principal.hasPermission(MANAGE_ALL_PERMISSION)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只能查看自己的预约单");
        }
    }
}
