package com.sunny.trading.service;

import com.sunny.trading.api.request.LoginRequest;
import com.sunny.trading.api.response.LoginResponse;
import com.sunny.trading.domain.UserAccount;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final UserAccountService userAccountService;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;

    public AuthService(UserAccountService userAccountService, PasswordEncoder passwordEncoder, JwtTokenService jwtTokenService) {
        this.userAccountService = userAccountService;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
    }

    public LoginResponse login(LoginRequest request) {
        UserAccount userAccount = userAccountService.get(request.userId());
        if (!passwordEncoder.matches(request.password(), userAccount.getPasswordHash())) {
            throw new BadCredentialsException("Invalid credentials");
        }

        JwtTokenService.TokenIssueResult token = jwtTokenService.issueAccessToken(userAccount);
        return new LoginResponse("Bearer", token.token(), token.expiresAt(), userAccount.getUserId(), userAccount.getRole());
    }
}
