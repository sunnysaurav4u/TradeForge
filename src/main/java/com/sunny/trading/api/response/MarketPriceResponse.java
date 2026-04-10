package com.sunny.trading.api.response;

import com.sunny.trading.domain.MarketPrice;

import java.math.BigDecimal;
import java.time.Instant;

public record MarketPriceResponse(
        String symbol,
        BigDecimal lastTradedPrice,
        BigDecimal dayHigh,
        BigDecimal dayLow,
        long volume,
        Instant updatedAt
) {
    public static MarketPriceResponse from(MarketPrice marketPrice) {
        return new MarketPriceResponse(
                marketPrice.getSymbol(),
                marketPrice.getLastTradedPrice(),
                marketPrice.getDayHigh(),
                marketPrice.getDayLow(),
                marketPrice.getVolume(),
                marketPrice.getUpdatedAt()
        );
    }
}
