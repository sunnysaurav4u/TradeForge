package com.sunny.trading.service;

import com.sunny.trading.domain.UserAccount;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
public class JwtTokenService {
    private final JwtEncoder jwtEncoder;
    private final String issuer;
    private final Duration accessTokenTtl;

    public JwtTokenService(
            JwtEncoder jwtEncoder,
            @Value("${trading.security.jwt.issuer}") String issuer,
            @Value("${trading.security.jwt.access-token-ttl-minutes}") long accessTokenTtlMinutes
    ) {
        this.jwtEncoder = jwtEncoder;
        this.issuer = issuer;
        this.accessTokenTtl = Duration.ofMinutes(accessTokenTtlMinutes);
    }

    public TokenIssueResult issueAccessToken(UserAccount userAccount, UUID refreshTokenId) {
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plus(accessTokenTtl);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .subject(userAccount.getUserId())
                .claim("role", userAccount.getRole().name())
                .claim("session_id", refreshTokenId.toString())
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(() -> "HS256").build(), claims)).getTokenValue();
        return new TokenIssueResult(token, expiresAt);
    }

    public record TokenIssueResult(String token, Instant expiresAt) {
    }
}
