package com.sunny.trading.service;

import com.sunny.trading.api.request.CreateUserRequest;
import com.sunny.trading.domain.UserAccount;
import com.sunny.trading.repository.UserAccountRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserAccountService {
    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;

    public UserAccountService(UserAccountRepository userAccountRepository, PasswordEncoder passwordEncoder) {
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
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
}
