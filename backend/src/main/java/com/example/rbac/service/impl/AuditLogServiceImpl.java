package com.example.rbac.service.impl;

import com.example.rbac.common.PageResult;
import com.example.rbac.common.PageUtils;
import com.example.rbac.domain.AuditLog;
import com.example.rbac.repository.AuditLogRepository;
import com.example.rbac.security.SecurityUtils;
import com.example.rbac.security.UserPrincipal;
import com.example.rbac.service.AuditLogService;
import com.example.rbac.vo.AuditLogVO;
import jakarta.persistence.criteria.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

@Service
public class AuditLogServiceImpl implements AuditLogService {

    private static final Logger log = LoggerFactory.getLogger(AuditLogServiceImpl.class);

    private final AuditLogRepository auditLogRepository;

    public AuditLogServiceImpl(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Override
    @Transactional
    public void record(String action, String targetType, Long targetId, String detail) {
        try {
            AuditLog entity = new AuditLog();
            SecurityUtils.currentPrincipal().ifPresent(principal -> {
                entity.setUserId(principal.id());
                entity.setUsername(principal.username());
            });
            entity.setAction(action);
            entity.setTargetType(targetType);
            entity.setTargetId(targetId);
            entity.setDetail(detail);
            auditLogRepository.save(entity);
        } catch (Exception ex) {
            // 审计日志写入失败不应影响主业务
            log.warn("审计日志写入失败: {}", ex.getMessage());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<AuditLogVO> page(String keyword, String action, int page, int size) {
        Specification<AuditLog> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(keyword)) {
                String like = "%" + keyword.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("username")), like),
                        cb.like(cb.lower(root.get("detail")), like),
                        cb.like(cb.lower(root.get("targetType")), like)));
            }
            if (StringUtils.hasText(action)) {
                predicates.add(cb.equal(root.get("action"), action));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<AuditLog> result = auditLogRepository.findAll(specification,
                PageUtils.of(page, size, Sort.by(Sort.Direction.DESC, "id")));
        return PageResult.of(result, AuditLogVO::from);
    }
}
