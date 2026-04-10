package com.sunny.trading.repository;

import com.sunny.trading.domain.TradeNotification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TradeNotificationRepository extends JpaRepository<TradeNotification, UUID> {
    List<TradeNotification> findByUserIdOrderByCreatedAtDesc(String userId);
}
