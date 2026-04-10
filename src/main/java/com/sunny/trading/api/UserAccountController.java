package com.sunny.trading.api;

import com.sunny.trading.api.request.CreateUserRequest;
import com.sunny.trading.api.response.UserAccountResponse;
import com.sunny.trading.service.UserAccountService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserAccountController {
    private final UserAccountService userAccountService;

    public UserAccountController(UserAccountService userAccountService) {
        this.userAccountService = userAccountService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public UserAccountResponse create(@Valid @RequestBody CreateUserRequest request) {
        return UserAccountResponse.from(userAccountService.create(request));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<UserAccountResponse> list() {
        return userAccountService.list().stream()
                .map(UserAccountResponse::from)
                .toList();
    }

    @GetMapping("/{userId}")
    @PreAuthorize("hasRole('ADMIN') or #userId == authentication.name")
    public UserAccountResponse get(@PathVariable String userId) {
        return UserAccountResponse.from(userAccountService.get(userId));
    }
}
