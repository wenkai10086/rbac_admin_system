package com.example.rbac.repository;

import com.example.rbac.domain.Permission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface PermissionRepository extends JpaRepository<Permission, Long> {

    List<Permission> findAllByOrderByGroupNameAscIdAsc();

    List<Permission> findByIdIn(Collection<Long> ids);

    boolean existsByCode(String code);
}
