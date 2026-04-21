package com.sunny.trading.api.response;

import com.sunny.trading.domain.Holding;

import java.math.BigDecimal;
import java.util.UUID;

public record HoldingResponse(
        UUID holdingId,
        String userId,
        String symbol,
        long quantity,
        BigDecimal averagePrice,
        BigDecimal realizedPnl,
        BigDecimal currentMarketPrice,
        BigDecimal marketValue,
        BigDecimal unrealizedPnl,
        BigDecimal totalPnl
) {
    public static HoldingResponse from(
            Holding holding,
            BigDecimal currentMarketPrice,
            BigDecimal marketValue,
            BigDecimal unrealizedPnl,
            BigDecimal totalPnl
    ) {
        return new HoldingResponse(
                holding.getHoldingId(),
                holding.getUserId(),
                holding.getSymbol(),
                holding.getQuantity(),
                holding.getAveragePrice(),
                holding.getRealizedPnl(),
                currentMarketPrice,
                marketValue,
                unrealizedPnl,
                totalPnl
        );
    }
}
