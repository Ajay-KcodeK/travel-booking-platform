package com.ajay.travelbooking.platform.internal;

import com.ajay.travelbooking.platform.OutboxWriter;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Component
class JpaOutboxWriter implements OutboxWriter {

    private final OutboxEventRepository repository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    JpaOutboxWriter(OutboxEventRepository repository, ObjectMapper objectMapper, Clock clock) {
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    @Override
    public void append(
            String eventType,
            int eventVersion,
            String aggregateType,
            String aggregateId,
            Object payload) {
        repository.save(new OutboxEventEntity(
                UUID.randomUUID(),
                eventType,
                eventVersion,
                aggregateType,
                aggregateId,
                serialize(payload),
                Instant.now(clock)));
    }

    private String serialize(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JacksonException exception) {
            throw new IllegalStateException("Could not serialize outbox payload", exception);
        }
    }
}
