package com.sunny.trading.api.request;

import com.sunny.trading.domain.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @NotBlank String userId,
        @Email @NotBlank String email,
        @NotBlank String fullName,
        @NotBlank @Size(min = 8) String password,
        @NotNull UserRole role
) {
}
