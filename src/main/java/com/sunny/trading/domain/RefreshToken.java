package com.sunny.trading.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "refresh_tokens")
public class RefreshToken {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID refreshTokenId;

    @Column(nullable = false)
    private String userId;

    @Column(nullable = false, unique = true, length = 128)
    private String tokenHash;

    @Column(nullable = false)
    private Instant expiresAt;

    @Column
    private Instant revokedAt;

    @Column(nullable = false)
    private Instant createdAt;

    @Column
    private String createdIpAddress;

    @Column(length = 1000)
    private String createdUserAgent;

    @Column(length = 120)
    private String deviceLabel;

    protected RefreshToken() {
    }

    public RefreshToken(String userId, String tokenHash, Instant expiresAt, String createdIpAddress, String createdUserAgent) {
        this.userId = userId;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
        this.createdAt = Instant.now();
        this.createdIpAddress = createdIpAddress;
        this.createdUserAgent = createdUserAgent;
    }

    public boolean isActiveAt(Instant instant) {
        return revokedAt == null && expiresAt.isAfter(instant);
    }

    public void revoke() {
        this.revokedAt = Instant.now();
    }

    public void updateDeviceLabel(String deviceLabel) {
        this.deviceLabel = deviceLabel;
    }

    public UUID getRefreshTokenId() {
        return refreshTokenId;
    }

    public String getUserId() {
        return userId;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public String getCreatedIpAddress() {
        return createdIpAddress;
    }

    public String getCreatedUserAgent() {
        return createdUserAgent;
    }

    public String getDeviceLabel() {
        return deviceLabel;
    }
}
