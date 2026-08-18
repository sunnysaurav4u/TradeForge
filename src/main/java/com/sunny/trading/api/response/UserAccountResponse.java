package com.sunny.trading.api.response;

import com.sunny.trading.domain.UserAccount;
import com.sunny.trading.domain.UserRole;

public record UserAccountResponse(
        String userId,
        String email,
        String fullName,
        UserRole role,
        boolean enabled,
        boolean locked,
        int failedLoginAttempts
) {
    public static UserAccountResponse from(UserAccount userAccount) {
        return new UserAccountResponse(
                userAccount.getUserId(),
                userAccount.getEmail(),
                userAccount.getFullName(),
                userAccount.getRole(),
                userAccount.isEnabled(),
                userAccount.isLocked(),
                userAccount.getFailedLoginAttempts()
        );
    }
}
