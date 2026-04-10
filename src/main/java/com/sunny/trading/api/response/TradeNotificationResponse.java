package com.sunny.trading.api.response;

import com.sunny.trading.domain.NotificationStatus;
import com.sunny.trading.domain.TradeNotification;

import java.time.Instant;
import java.util.UUID;

public record TradeNotificationResponse(
        UUID notificationId,
        String userId,
        String symbol,
        String message,
        NotificationStatus status,
        Instant createdAt
) {
    public static TradeNotificationResponse from(TradeNotification notification) {
        return new TradeNotificationResponse(
                notification.getNotificationId(),
                notification.getUserId(),
                notification.getSymbol(),
                notification.getMessage(),
                notification.getStatus(),
                notification.getCreatedAt()
        );
    }
}
