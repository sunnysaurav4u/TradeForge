package com.sunny.trading.api.response;

import com.sunny.trading.domain.Wallet;

import java.math.BigDecimal;

public record WalletResponse(
        String userId,
        BigDecimal availableCash,
        BigDecimal heldCash,
        BigDecimal totalCash
) {
    public static WalletResponse from(Wallet wallet) {
        return new WalletResponse(
                wallet.getUserId(),
                wallet.getAvailableCash(),
                wallet.getHeldCash(),
                wallet.getTotalCash()
        );
    }
}
