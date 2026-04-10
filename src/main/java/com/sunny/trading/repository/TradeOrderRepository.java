package com.sunny.trading.repository;

import com.sunny.trading.domain.TradeOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TradeOrderRepository extends JpaRepository<TradeOrder, UUID> {
    List<TradeOrder> findByUserIdOrderByCreatedAtDesc(String userId);
}
