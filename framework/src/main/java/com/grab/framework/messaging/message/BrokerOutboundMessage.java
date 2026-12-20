package com.grab.framework.messaging.message;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public record BrokerOutboundMessage(
        UUID messageId,
        String eventType,
        int schemaVersion,
        String partitionKey,
        Instant occurredAt,
        String traceId,
        String contentType,
        Map<String, String> headers,
        String payload
) {

    public BrokerOutboundMessage {
        Objects.requireNonNull(messageId, "messageId is required");
        Objects.requireNonNull(eventType, "eventType is required");
        if (eventType.isBlank()) {
            throw new IllegalArgumentException("eventType must not be blank");
        }
        if (schemaVersion < 1) {
            throw new IllegalArgumentException("schemaVersion must be positive");
        }
        Objects.requireNonNull(occurredAt, "occurredAt is required");
        Objects.requireNonNull(payload, "payload is required");
        if (payload.isBlank()) {
            throw new IllegalArgumentException("payload must not be blank");
        }
        eventType = eventType.trim();
        partitionKey = partitionKey == null || partitionKey.isBlank() ? null : partitionKey.trim();
        traceId = traceId == null || traceId.isBlank() ? null : traceId.trim();
        contentType = contentType == null || contentType.isBlank()
                ? BrokerHeaders.JSON_CONTENT_TYPE
                : contentType.trim();
        headers = headers == null ? Map.of() : Map.copyOf(headers);
    }

    public BrokerOutboundMessage(
            UUID messageId,
            String eventType,
            int schemaVersion,
            String partitionKey,
            Instant occurredAt,
            String traceId,
            String payload
    ) {
        this(
                messageId,
                eventType,
                schemaVersion,
                partitionKey,
                occurredAt,
                traceId,
                BrokerHeaders.JSON_CONTENT_TYPE,
                Map.of(),
                payload
        );
    }
}
