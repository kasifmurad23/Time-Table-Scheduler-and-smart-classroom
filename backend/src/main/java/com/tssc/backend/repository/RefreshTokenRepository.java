package com.tssc.backend.repository;

import com.tssc.backend.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, String> {
    Optional<RefreshToken> findByTokenHash(String hash);

    List<RefreshToken> findByUserIdAndRevokedAtIsNull(String userId);
}
