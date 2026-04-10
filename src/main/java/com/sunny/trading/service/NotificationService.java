package com.sunny.trading.service;

import com.sunny.trading.domain.NotificationStatus;
import com.sunny.trading.domain.TradeNotification;
import com.sunny.trading.repository.TradeNotificationRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class NotificationService {
    private final TradeNotificationRepository notificationRepository;

    public NotificationService(TradeNotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    public TradeNotification send(String userId, String symbol, String message) {
        return notificationRepository.save(new TradeNotification(userId, symbol, message, NotificationStatus.SENT));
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
