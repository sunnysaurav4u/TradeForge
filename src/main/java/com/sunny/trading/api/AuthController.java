package com.sunny.trading.api;

import com.sunny.trading.api.request.LoginRequest;
import com.sunny.trading.api.request.RefreshTokenRequest;
import com.sunny.trading.api.request.UpdateSessionLabelRequest;
import com.sunny.trading.api.response.LoginResponse;
import com.sunny.trading.api.response.RefreshTokenSessionResponse;
import com.sunny.trading.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/refresh")
    public LoginResponse refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return authService.refresh(request);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody RefreshTokenRequest request) {
        authService.logout(request);
    }

    @GetMapping("/sessions")
    public List<RefreshTokenSessionResponse> listSessions(Authentication authentication) {
        return authService.listSessions(authentication.getName(), authentication);
    }

    @DeleteMapping("/sessions/{refreshTokenId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokeSession(@PathVariable UUID refreshTokenId, Authentication authentication) {
        authService.revokeSession(authentication.getName(), refreshTokenId);
    }

    @PutMapping("/sessions/{refreshTokenId}/label")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateSessionLabel(
            @PathVariable UUID refreshTokenId,
            @Valid @RequestBody UpdateSessionLabelRequest request,
            Authentication authentication
    ) {
        authService.updateSessionLabel(authentication.getName(), refreshTokenId, request);
    }

    @PutMapping("/sessions/current/label")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateCurrentSessionLabel(
            @Valid @RequestBody UpdateSessionLabelRequest request,
            Authentication authentication
    ) {
        authService.updateCurrentSessionLabel(authentication.getName(), authentication, request);
    }

    @PostMapping("/sessions/revoke-others")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokeOtherSessions(Authentication authentication) {
        authService.revokeOtherSessions(authentication.getName(), authentication);
    }
}
