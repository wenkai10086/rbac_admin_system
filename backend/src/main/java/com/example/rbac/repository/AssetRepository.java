package com.example.rbac.repository;

import com.example.rbac.domain.Asset;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AssetRepository extends JpaRepository<Asset, Long>, JpaSpecificationExecutor<Asset> {

    boolean existsByCode(String code);

    boolean existsByCodeAndIdNot(String code, Long id);

    @Query("select a from Asset a join fetch a.owner where a.id = :id")
    Optional<Asset> findWithOwnerById(@Param("id") Long id);

    long countByOwnerId(Long ownerId);
}
