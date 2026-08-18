package com.sunny.trading.service;

import com.sunny.trading.domain.OutboxEvent;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class OutboxPublisher {
    private final OutboxService outboxService;
    private final boolean enabled;

    public OutboxPublisher(
            OutboxService outboxService,
            @Value("${trading.outbox.publisher.enabled:true}") boolean enabled
    ) {
        this.outboxService = outboxService;
        this.enabled = enabled;
    }

    @Scheduled(fixedDelayString = "${trading.outbox.publisher.fixed-delay-ms:5000}")
    @Transactional
    public void publishPendingBatch() {
        if (!enabled) {
            return;
        }
        publishPendingBatchNow();
    }

    @Transactional
    public int publishPendingBatchNow() {
        List<OutboxEvent> events = outboxService.listPendingBatch();
        for (OutboxEvent event : events) {
            outboxService.publish(event);
        }
        return events.size();
    }
}
