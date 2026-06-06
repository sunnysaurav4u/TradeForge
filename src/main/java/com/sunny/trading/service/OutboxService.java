package com.sunny.trading.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sunny.trading.domain.OutboxEvent;
import com.sunny.trading.domain.OutboxEventStatus;
import com.sunny.trading.repository.OutboxEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class OutboxService {
    private static final Logger log = LoggerFactory.getLogger(OutboxService.class);

    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    public OutboxService(OutboxEventRepository outboxEventRepository, ObjectMapper objectMapper) {
        this.outboxEventRepository = outboxEventRepository;
        this.objectMapper = objectMapper;
    }

    public OutboxEvent record(String aggregateType, String aggregateId, String eventType, Object payload) {
        return outboxEventRepository.save(new OutboxEvent(
                aggregateType,
                aggregateId,
                eventType,
                serialize(payload)
        ));
    }

    public List<OutboxEvent> listPendingBatch() {
        return outboxEventRepository.findTop50ByStatusOrderByCreatedAtAsc(OutboxEventStatus.PENDING);
    }

    public void publish(OutboxEvent event) {
        try {
            log.info(
                    "outbox eventType={} aggregateType={} aggregateId={} payload={}",
                    event.getEventType(),
                    event.getAggregateType(),
                    event.getAggregateId(),
                    event.getPayload()
            );
            event.markPublished();
            outboxEventRepository.save(event);
        } catch (RuntimeException exception) {
            event.markFailed(truncateError(exception.getMessage()));
            outboxEventRepository.save(event);
            throw exception;
        }
    }

    public void retryFailed(OutboxEvent event) {
        event.retry();
        outboxEventRepository.save(event);
    }

    private String serialize(Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Unable to serialize outbox payload", exception);
        }
    }

    private String truncateError(String error) {
        if (error == null) {
            return null;
        }
        return error.length() <= 1000 ? error : error.substring(0, 1000);
    }
}
