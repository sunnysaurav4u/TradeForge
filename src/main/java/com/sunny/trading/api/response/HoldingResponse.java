package com.sunny.trading.api.response;

import com.sunny.trading.domain.Holding;

import java.math.BigDecimal;
import java.util.UUID;

public record HoldingResponse(
        UUID holdingId,
        String userId,
        String symbol,
        long quantity,
        BigDecimal averagePrice
) {
    public static HoldingResponse from(Holding holding) {
        return new HoldingResponse(
                holding.getHoldingId(),
                holding.getUserId(),
                holding.getSymbol(),
                holding.getQuantity(),
                holding.getAveragePrice()
        );
    }
}
