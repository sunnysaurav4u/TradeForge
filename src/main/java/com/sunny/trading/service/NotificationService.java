package com.sunny.trading.service;

import com.sunny.trading.domain.NotificationStatus;
import com.sunny.trading.domain.TradeNotification;
import com.sunny.trading.repository.TradeNotificationRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class NotificationService {
    private final TradeNotificationRepository notificationRepository;
    private final OutboxService outboxService;

    public NotificationService(TradeNotificationRepository notificationRepository, OutboxService outboxService) {
        this.notificationRepository = notificationRepository;
        this.outboxService = outboxService;
    }

    public TradeNotification send(String userId, String symbol, String message) {
        TradeNotification notification = notificationRepository.save(new TradeNotification(userId, symbol, message, NotificationStatus.SENT));
        outboxService.record(
                "NOTIFICATION",
                notification.getNotificationId().toString(),
                "NOTIFICATION_SENT",
                Map.of(
                        "notificationId", notification.getNotificationId().toString(),
                        "userId", notification.getUserId(),
                        "symbol", notification.getSymbol(),
                        "status", notification.getStatus().name(),
                        "message", notification.getMessage()
                )
        );
        return notification;
    }

    public List<TradeNotification> listByUser(String userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public List<TradeNotification> listAll() {
        return notificationRepository.findAll();
    }

    public void delete(UUID notificationId) {
        notificationRepository.deleteById(notificationId);
    }
}
