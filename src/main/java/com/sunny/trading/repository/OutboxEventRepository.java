package com.sunny.trading.repository;

import com.sunny.trading.domain.OutboxEvent;
import com.sunny.trading.domain.OutboxEventStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {
    List<OutboxEvent> findTop50ByStatusOrderByCreatedAtAsc(OutboxEventStatus status);
    List<OutboxEvent> findByAggregateIdOrderByCreatedAtAsc(String aggregateId);
}
