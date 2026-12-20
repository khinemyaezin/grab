package com.grab.framework.messaging.message;

import java.time.Instant;
import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public record BrokerInboundMessage(
        UUID messageId,
        String eventType,
        int schemaVersion,
        String partitionKey,
        Instant occurredAt,
        String traceId,
        String contentType,
        Map<String, String> headers,
        byte[] rawPayload,
        String payload,
        String topic,
        int partition,
        long offset
) {

    public BrokerInboundMessage {
        Objects.requireNonNull(messageId, "messageId is required");
        Objects.requireNonNull(eventType, "eventType is required");
        Objects.requireNonNull(occurredAt, "occurredAt is required");
        Objects.requireNonNull(rawPayload, "rawPayload is required");
        Objects.requireNonNull(payload, "payload is required");
        Objects.requireNonNull(topic, "topic is required");
        headers = headers == null ? Map.of() : Map.copyOf(headers);
        int rawLength = rawPayload.length;
        rawPayload = Arrays.copyOf(rawPayload, rawLength);
    }

    @Override
    public byte[] rawPayload() {
        int rawLength = rawPayload.length;
        return Arrays.copyOf(rawPayload, rawLength);
    }
}
