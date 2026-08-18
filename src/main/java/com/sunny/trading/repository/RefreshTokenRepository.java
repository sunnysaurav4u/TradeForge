package com.sunny.trading.repository;

import com.sunny.trading.domain.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {
    Optional<RefreshToken> findByTokenHash(String tokenHash);
    List<RefreshToken> findAllByUserId(String userId);
    List<RefreshToken> findAllByUserIdOrderByCreatedAtDesc(String userId);
    Optional<RefreshToken> findByRefreshTokenIdAndUserId(UUID refreshTokenId, String userId);
}
