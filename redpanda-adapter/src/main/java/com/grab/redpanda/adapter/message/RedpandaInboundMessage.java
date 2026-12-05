package com.grab.redpanda.adapter.message;

import java.time.Instant;
import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public record RedpandaInboundMessage(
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

    public RedpandaInboundMessage {
        Objects.requireNonNull(messageId, "messageId is required");
        Objects.requireNonNull(eventType, "eventType is required");
        Objects.requireNonNull(occurredAt, "occurredAt is required");
        Objects.requireNonNull(rawPayload, "rawPayload is required");
        Objects.requireNonNull(payload, "payload is required");
        Objects.requireNonNull(topic, "topic is required");
        headers = headers == null ? Map.of() : Map.copyOf(headers);
        rawPayload = Arrays.copyOf(rawPayload, rawPayload.length);
    }

    @Override
    public byte[] rawPayload() {
        return Arrays.copyOf(rawPayload, rawPayload.length);
    }
}
