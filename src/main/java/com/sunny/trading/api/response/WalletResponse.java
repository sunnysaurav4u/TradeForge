package com.sunny.trading.api.response;

import com.sunny.trading.domain.Wallet;

import java.math.BigDecimal;

public record WalletResponse(
        String userId,
        BigDecimal availableCash
) {
    public static WalletResponse from(Wallet wallet) {
        return new WalletResponse(wallet.getUserId(), wallet.getAvailableCash());
    }
}
