package com.sunny.trading.service;

import com.sunny.trading.api.request.CreateUserRequest;
import com.sunny.trading.api.request.UpdateUserStatusRequest;
import com.sunny.trading.domain.UserAccount;
import com.sunny.trading.repository.UserAccountRepository;
import jakarta.transaction.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class UserAccountService {
    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecurityAuditService securityAuditService;

    public UserAccountService(
            UserAccountRepository userAccountRepository,
            PasswordEncoder passwordEncoder,
            SecurityAuditService securityAuditService
    ) {
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.securityAuditService = securityAuditService;
    }

    public UserAccount create(CreateUserRequest request) {
        if (userAccountRepository.existsById(request.userId())) {
            throw new IllegalArgumentException("User already exists: " + request.userId());
        }
        return userAccountRepository.save(new UserAccount(
                request.userId(),
                request.email(),
                request.fullName(),
                passwordEncoder.encode(request.password()),
                request.role()
        ));
    }

    public UserAccount get(String userId) {
        return userAccountRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));
    }

    public List<UserAccount> list() {
        return userAccountRepository.findAll();
    }

    @Transactional
    public UserAccount recordSuccessfulLogin(String userId) {
        UserAccount userAccount = get(userId);
        userAccount.recordSuccessfulLogin();
        return userAccountRepository.save(userAccount);
    }

    @Transactional
    public UserAccount recordFailedLogin(String userId, int maxFailedAttempts) {
        UserAccount userAccount = get(userId);
        userAccount.recordFailedLogin(maxFailedAttempts);
        return userAccountRepository.save(userAccount);
    }

    @Transactional
    public UserAccount updateStatus(String userId, UpdateUserStatusRequest request) {
        UserAccount userAccount = get(userId);
        userAccount.setEnabled(request.enabled());
        userAccount.setLocked(request.locked());
        UserAccount savedUserAccount = userAccountRepository.save(userAccount);
        securityAuditService.recordForCurrentActor(
                savedUserAccount.getUserId(),
                "USER_STATUS_UPDATED",
                Map.of(
                        "enabled", savedUserAccount.isEnabled(),
                        "locked", savedUserAccount.isLocked()
                )
        );
        return savedUserAccount;
    }
}
