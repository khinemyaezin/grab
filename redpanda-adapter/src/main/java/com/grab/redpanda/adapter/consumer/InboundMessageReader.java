package com.grab.redpanda.adapter.consumer;

import com.grab.redpanda.adapter.exception.InvalidRedpandaMessageException;
import com.grab.redpanda.adapter.message.RedpandaHeaders;
import com.grab.redpanda.adapter.message.RedpandaInboundMessage;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.apache.kafka.common.header.Headers;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class InboundMessageReader {

    private final Duration replayWindow;
    private final Clock clock;

    public InboundMessageReader(Duration replayWindow, Clock clock) {
        this.replayWindow = replayWindow;
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    public RedpandaInboundMessage read(ConsumerRecord<String, byte[]> record) {
        Objects.requireNonNull(record, "record is required");
        Headers headers = record.headers();
        String messageIdRaw = readRequiredHeader(headers, RedpandaHeaders.EVENT_ID);
        UUID messageId = parseMessageId(messageIdRaw);
        String eventType = readRequiredHeader(headers, RedpandaHeaders.EVENT_TYPE);
        String schemaVersionRaw = readRequiredHeader(headers, RedpandaHeaders.SCHEMA_VERSION);
        int schemaVersion = parseSchemaVersion(schemaVersionRaw);
        String occurredAtRaw = readRequiredHeader(headers, RedpandaHeaders.OCCURRED_AT);
        Instant occurredAt = parseOccurredAt(occurredAtRaw);
        validateReplayWindow(occurredAt, messageId);

        String contentType = validateAndReadContentType(headers);
        String traceId = readOptionalHeader(headers, RedpandaHeaders.TRACE_ID);
        Map<String, String> headerMap = collectHeaders(headers);
        byte[] rawPayload = validateRawPayload(record.value());
        String payload = decodePayload(rawPayload);

        return new RedpandaInboundMessage(
                messageId,
                eventType,
                schemaVersion,
                record.key(),
                occurredAt,
                traceId,
                contentType,
                headerMap,
                rawPayload,
                payload,
                record.topic(),
                record.partition(),
                record.offset()
        );
    }

    private String readRequiredHeader(Headers headers, String name) {
        String value = readOptionalHeader(headers, name);
        if (value == null || value.isBlank()) {
            throw new InvalidRedpandaMessageException("Missing required header: " + name);
        }
        return value;
    }

    private String readOptionalHeader(Headers headers, String name) {
        if (headers == null) {
            return null;
        }
        Header header = headers.lastHeader(name);
        if (header == null || header.value() == null) {
            return null;
        }
        byte[] rawValue = header.value();
        String decoded = new String(rawValue, StandardCharsets.UTF_8);
        String trimmed = decoded.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private UUID parseMessageId(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            throw new InvalidRedpandaMessageException("Invalid event-id UUID header: " + value, exception);
        }
    }

    private int parseSchemaVersion(String value) {
        try {
            int version = Integer.parseInt(value);
            if (version < 1) {
                throw new InvalidRedpandaMessageException("schema-version must be positive: " + value);
            }
            return version;
        } catch (NumberFormatException exception) {
            throw new InvalidRedpandaMessageException("Invalid schema-version header: " + value, exception);
        }
    }

    private Instant parseOccurredAt(String value) {
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException exception) {
            throw new InvalidRedpandaMessageException("Invalid occurred-at timestamp header: " + value, exception);
        }
    }

    private void validateReplayWindow(Instant occurredAt, UUID messageId) {
        if (replayWindow == null || replayWindow.isZero() || replayWindow.isNegative()) {
            return;
        }
        Instant now = clock.instant();
        Instant cutoff = now.minus(replayWindow);
        if (occurredAt.isBefore(cutoff)) {
            throw new InvalidRedpandaMessageException(
                    "Message exceeded replay window messageId=" + messageId + " occurredAt=" + occurredAt
            );
        }
    }

    private String validateAndReadContentType(Headers headers) {
        String contentType = readOptionalHeader(headers, RedpandaHeaders.CONTENT_TYPE);
        if (contentType == null) {
            return RedpandaHeaders.JSON_CONTENT_TYPE;
        }
        if (!RedpandaHeaders.JSON_CONTENT_TYPE.equalsIgnoreCase(contentType)) {
            throw new InvalidRedpandaMessageException("Unsupported content-type header: " + contentType);
        }
        return contentType;
    }

    private Map<String, String> collectHeaders(Headers headers) {
        Map<String, String> collected = new LinkedHashMap<>();
        if (headers == null) {
            return collected;
        }
        for (Header header : headers) {
            byte[] rawValue = header.value();
            if (rawValue == null) {
                continue;
            }
            String key = header.key();
            String value = new String(rawValue, StandardCharsets.UTF_8);
            collected.put(key, value);
        }
        return collected;
    }

    private byte[] validateRawPayload(byte[] rawPayload) {
        if (rawPayload == null || rawPayload.length == 0) {
            throw new InvalidRedpandaMessageException("Missing message payload bytes");
        }
        return rawPayload;
    }

    private String decodePayload(byte[] rawPayload) {
        String payload = new String(rawPayload, StandardCharsets.UTF_8);
        if (payload.isBlank()) {
            throw new InvalidRedpandaMessageException("Blank message payload");
        }
        return payload;
    }
}
