package com.grab.redpanda.adapter.consumer;

import com.grab.framework.messaging.exception.InvalidBrokerMessageException;
import com.grab.framework.messaging.message.BrokerHeaders;
import com.grab.framework.messaging.message.BrokerInboundMessage;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.apache.kafka.common.header.Headers;

import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class InboundMessageReader {

    private static final String CHARSET_PREFIX = "charset=";
    private static final String UTF_8_NAME = "utf-8";

    private final Duration replayWindow;
    private final Clock clock;

    public InboundMessageReader(Duration replayWindow, Clock clock) {
        if (replayWindow != null && replayWindow.isNegative()) {
            throw new IllegalArgumentException("replayWindow must not be negative");
        }
        this.replayWindow = replayWindow;
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    public EnvelopeHeader readEnvelopeHeader(ConsumerRecord<String, byte[]> record) {
        Objects.requireNonNull(record, "record is required");
        Headers headers = record.headers();
        String messageIdRaw = readRequiredHeader(headers, BrokerHeaders.EVENT_ID);
        UUID messageId = parseMessageId(messageIdRaw);
        String eventType = readRequiredHeader(headers, BrokerHeaders.EVENT_TYPE);
        String schemaVersionRaw = readRequiredHeader(headers, BrokerHeaders.SCHEMA_VERSION);
        int schemaVersion = parseSchemaVersion(schemaVersionRaw);
        return new EnvelopeHeader(messageId, eventType, schemaVersion);
    }

    public String readTraceId(ConsumerRecord<String, byte[]> record) {
        Objects.requireNonNull(record, "record is required");
        Headers headers = record.headers();
        return readOptionalHeader(headers, BrokerHeaders.TRACE_ID);
    }

    public BrokerInboundMessage read(ConsumerRecord<String, byte[]> record) {
        EnvelopeHeader envelopeHeader = readEnvelopeHeader(record);
        return read(record, envelopeHeader);
    }

    public BrokerInboundMessage read(ConsumerRecord<String, byte[]> record, EnvelopeHeader envelopeHeader) {
        Objects.requireNonNull(record, "record is required");
        Objects.requireNonNull(envelopeHeader, "envelopeHeader is required");
        Headers headers = record.headers();
        UUID messageId = envelopeHeader.messageId();
        String eventType = envelopeHeader.eventType();
        int schemaVersion = envelopeHeader.schemaVersion();

        String occurredAtRaw = readRequiredHeader(headers, BrokerHeaders.OCCURRED_AT);
        Instant occurredAt = parseOccurredAt(occurredAtRaw);
        validateReplayWindow(occurredAt, messageId);

        String contentType = validateAndReadContentType(headers);
        String traceId = readOptionalHeader(headers, BrokerHeaders.TRACE_ID);
        Map<String, String> headerMap = collectHeaders(headers);
        byte[] recordValue = record.value();
        byte[] rawPayload = validateRawPayload(recordValue);
        String payload = decodePayload(rawPayload);
        String partitionKey = record.key();
        String topic = record.topic();
        int partition = record.partition();
        long offset = record.offset();

        return new BrokerInboundMessage(
                messageId,
                eventType,
                schemaVersion,
                partitionKey,
                occurredAt,
                traceId,
                contentType,
                headerMap,
                rawPayload,
                payload,
                topic,
                partition,
                offset
        );
    }

    private String readRequiredHeader(Headers headers, String name) {
        String value = readOptionalHeader(headers, name);
        if (value == null || value.isBlank()) {
            throw new InvalidBrokerMessageException("Missing required header: " + name);
        }
        return value;
    }

    private String readOptionalHeader(Headers headers, String name) {
        if (headers == null) {
            return null;
        }
        Header header = headers.lastHeader(name);
        if (header == null) {
            return null;
        }
        byte[] rawValue = header.value();
        if (rawValue == null) {
            return null;
        }
        String decoded = new String(rawValue, StandardCharsets.UTF_8);
        String trimmed = decoded.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private UUID parseMessageId(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            throw new InvalidBrokerMessageException("Invalid event-id UUID header: " + value, exception);
        }
    }

    private int parseSchemaVersion(String value) {
        try {
            int version = Integer.parseInt(value);
            if (version < 1) {
                throw new InvalidBrokerMessageException("schema-version must be positive: " + value);
            }
            return version;
        } catch (NumberFormatException exception) {
            throw new InvalidBrokerMessageException("Invalid schema-version header: " + value, exception);
        }
    }

    private Instant parseOccurredAt(String value) {
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException exception) {
            throw new InvalidBrokerMessageException("Invalid occurred-at timestamp header: " + value, exception);
        }
    }

    private void validateReplayWindow(Instant occurredAt, UUID messageId) {
        if (replayWindow == null || replayWindow.isZero()) {
            return;
        }
        Instant now = clock.instant();
        Instant cutoff = now.minus(replayWindow);
        if (occurredAt.isBefore(cutoff)) {
            throw new InvalidBrokerMessageException(
                    "Message exceeded replay window messageId=" + messageId + " occurredAt=" + occurredAt
            );
        }
    }

    private String validateAndReadContentType(Headers headers) {
        String contentType = readOptionalHeader(headers, BrokerHeaders.CONTENT_TYPE);
        if (contentType == null) {
            return BrokerHeaders.JSON_CONTENT_TYPE;
        }
        String[] parts = contentType.split(";");
        String rawMediaType = parts[0];
        String mediaType = rawMediaType.trim();
        if (!BrokerHeaders.JSON_CONTENT_TYPE.equalsIgnoreCase(mediaType)) {
            throw new InvalidBrokerMessageException("Unsupported content-type header: " + contentType);
        }
        for (int index = 1; index < parts.length; index++) {
            String rawParam = parts[index];
            String param = rawParam.trim();
            String lowerParam = param.toLowerCase(Locale.ROOT);
            if (lowerParam.startsWith(CHARSET_PREFIX)) {
                int prefixLength = CHARSET_PREFIX.length();
                String rawCharset = lowerParam.substring(prefixLength);
                String charset = rawCharset.trim();
                String unquoted = stripQuotes(charset);
                if (!UTF_8_NAME.equals(unquoted)) {
                    throw new InvalidBrokerMessageException("Unsupported content-type charset: " + contentType);
                }
            }
        }
        return contentType;
    }

    private static String stripQuotes(String value) {
        int length = value.length();
        if (length >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            return value.substring(1, length - 1);
        }
        return value;
    }

    private Map<String, String> collectHeaders(Headers headers) {
        Map<String, String> collected = new LinkedHashMap<>();
        if (headers == null) {
            return collected;
        }
        for (Header header : headers) {
            String key = header.key();
            byte[] rawValue = header.value();
            if (rawValue == null) {
                collected.remove(key);
                continue;
            }
            String value = new String(rawValue, StandardCharsets.UTF_8);
            collected.put(key, value);
        }
        return collected;
    }

    private byte[] validateRawPayload(byte[] rawPayload) {
        if (rawPayload == null || rawPayload.length == 0) {
            throw new InvalidBrokerMessageException("Missing message payload bytes");
        }
        return rawPayload;
    }

    private String decodePayload(byte[] rawPayload) {
        CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder();
        decoder.onMalformedInput(CodingErrorAction.REPORT);
        decoder.onUnmappableCharacter(CodingErrorAction.REPORT);
        ByteBuffer buffer = ByteBuffer.wrap(rawPayload);
        try {
            CharBuffer decoded = decoder.decode(buffer);
            String payload = decoded.toString();
            if (payload.isBlank()) {
                throw new InvalidBrokerMessageException("Blank message payload");
            }
            return payload;
        } catch (CharacterCodingException exception) {
            throw new InvalidBrokerMessageException("Invalid UTF-8 message payload", exception);
        }
    }

    public record EnvelopeHeader(UUID messageId, String eventType, int schemaVersion) {
    }
}
