package com.example.rbac.repository;

import com.example.rbac.domain.TokenBlacklist;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;

public interface TokenBlacklistRepository extends JpaRepository<TokenBlacklist, String> {

    boolean existsByJti(String jti);

    long deleteByExpiresAtBefore(LocalDateTime time);
}
