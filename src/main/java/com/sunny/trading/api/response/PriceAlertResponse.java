package com.sunny.trading.api.response;

import com.sunny.trading.domain.AlertCondition;
import com.sunny.trading.domain.PriceAlert;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PriceAlertResponse(
        UUID alertId,
        String userId,
        String symbol,
        AlertCondition condition,
        BigDecimal triggerPrice,
        boolean active,
        Instant createdAt
) {
    public static PriceAlertResponse from(PriceAlert priceAlert) {
        return new PriceAlertResponse(
                priceAlert.getAlertId(),
                priceAlert.getUserId(),
                priceAlert.getSymbol(),
                priceAlert.getCondition(),
                priceAlert.getTriggerPrice(),
                priceAlert.isActive(),
                priceAlert.getCreatedAt()
        );
    }
}
