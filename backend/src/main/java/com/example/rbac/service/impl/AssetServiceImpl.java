package com.example.rbac.service.impl;

import com.example.rbac.common.BusinessException;
import com.example.rbac.common.ErrorCode;
import com.example.rbac.common.PageResult;
import com.example.rbac.common.PageUtils;
import com.example.rbac.domain.Asset;
import com.example.rbac.domain.User;
import com.example.rbac.dto.AssetRequest;
import com.example.rbac.repository.AssetRepository;
import com.example.rbac.repository.ReservationRepository;
import com.example.rbac.repository.UserRepository;
import com.example.rbac.security.SecurityUtils;
import com.example.rbac.security.UserPrincipal;
import com.example.rbac.service.AssetService;
import com.example.rbac.service.AuditLogService;
import com.example.rbac.vo.AssetVO;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

@Service
public class AssetServiceImpl implements AssetService {

    /** 拥有该权限即可跨用户管理设备，否则只能操作自己的数据 */
    public static final String MANAGE_ALL_PERMISSION = "asset:manage-all";

    private final AssetRepository assetRepository;
    private final ReservationRepository reservationRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public AssetServiceImpl(AssetRepository assetRepository,
                            ReservationRepository reservationRepository,
                            UserRepository userRepository,
                            AuditLogService auditLogService) {
        this.assetRepository = assetRepository;
        this.reservationRepository = reservationRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<AssetVO> page(String keyword, String status, String category, Long ownerId,
                                    int page, int size) {
        Specification<Asset> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(keyword)) {
                String like = "%" + keyword.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("code")), like),
                        cb.like(cb.lower(root.get("name")), like),
                        cb.like(cb.lower(root.get("category")), like)));
            }
            if (StringUtils.hasText(status)) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (StringUtils.hasText(category)) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            if (ownerId != null) {
                predicates.add(cb.equal(root.get("owner").get("id"), ownerId));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<Asset> result = assetRepository.findAll(specification,
                PageUtils.of(page, size, Sort.by(Sort.Direction.DESC, "id")));
        return PageResult.of(result, AssetVO::from);
    }

    @Override
    @Transactional(readOnly = true)
    public AssetVO get(Long id) {
        return AssetVO.from(findAsset(id));
    }

    @Override
    @Transactional
    public AssetVO create(AssetRequest request) {
        if (assetRepository.existsByCode(request.code())) {
            throw new BusinessException(ErrorCode.CONFLICT, "设备编号已存在");
        }
        UserPrincipal principal = SecurityUtils.requirePrincipal();
        User owner = userRepository.findById(principal.id())
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
        Asset asset = new Asset();
        asset.setCode(request.code());
        asset.setName(request.name());
        asset.setCategory(request.category());
        asset.setStatus(request.status());
        asset.setDescription(request.description());
        asset.setOwner(owner);
        Asset saved = assetRepository.save(asset);
        auditLogService.record("asset:create", "ASSET", saved.getId(), "创建设备 " + saved.getCode());
        return AssetVO.from(saved);
    }

    @Override
    @Transactional
    public AssetVO update(Long id, AssetRequest request) {
        Asset asset = findAsset(id);
        checkOwnership(asset);
        if (assetRepository.existsByCodeAndIdNot(request.code(), id)) {
            throw new BusinessException(ErrorCode.CONFLICT, "设备编号已存在");
        }
        asset.setCode(request.code());
        asset.setName(request.name());
        asset.setCategory(request.category());
        asset.setStatus(request.status());
        asset.setDescription(request.description());
        Asset saved = assetRepository.save(asset);
        auditLogService.record("asset:update", "ASSET", id, "更新设备 " + saved.getCode());
        return AssetVO.from(saved);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Asset asset = findAsset(id);
        checkOwnership(asset);
        if ("IN_USE".equals(asset.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "设备正在使用中，无法删除");
        }
        if (reservationRepository.countByAssetId(id) > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "该设备存在预约记录，无法删除");
        }
        assetRepository.delete(asset);
        auditLogService.record("asset:delete", "ASSET", id, "删除设备 " + asset.getCode());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AssetVO> options() {
        return assetRepository.findAll(Sort.by("id")).stream()
                .filter(asset -> "AVAILABLE".equals(asset.getStatus()))
                .map(AssetVO::from)
                .toList();
    }

    private Asset findAsset(Long id) {
        return assetRepository.findWithOwnerById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "设备不存在"));
    }

    /**
     * 数据归属校验（防水平越权）：普通用户只能操作自己创建的设备。
     */
    private void checkOwnership(Asset asset) {
        UserPrincipal principal = SecurityUtils.requirePrincipal();
        boolean owner = asset.getOwner().getId().equals(principal.id());
        if (!owner && !principal.hasPermission(MANAGE_ALL_PERMISSION)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只能操作自己创建的设备数据");
        }
    }
}
