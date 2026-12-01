package com.grab.redpanda.adapter.publisher;

import com.grab.redpanda.adapter.message.RedpandaHeaders;
import com.grab.redpanda.adapter.message.RedpandaOutboundMessage;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.Headers;
import org.apache.kafka.common.header.internals.RecordHeaders;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class DefaultProducerRecordFactory implements ProducerRecordFactory {

    @Override
    public ProducerRecord<String, String> create(String topic, RedpandaOutboundMessage message) {
        Objects.requireNonNull(topic, "topic is required");
        if (topic.isBlank()) {
            throw new IllegalArgumentException("topic must not be blank");
        }
        Objects.requireNonNull(message, "message is required");

        Headers headers = buildHeaders(message);
        Instant occurredAt = message.occurredAt();
        long timestamp = occurredAt.toEpochMilli();
        String partitionKey = message.partitionKey();
        String payload = message.payload();
        String targetTopic = topic.trim();
        return new ProducerRecord<>(targetTopic, null, timestamp, partitionKey, payload, headers);
    }

    private Headers buildHeaders(RedpandaOutboundMessage message) {
        Headers headers = new RecordHeaders();
        Map<String, String> customHeaders = message.headers();
        for (Map.Entry<String, String> entry : customHeaders.entrySet()) {
            addHeader(headers, entry.getKey(), entry.getValue());
        }

        UUID messageId = message.messageId();
        String messageIdText = messageId.toString();
        String schemaVersionText = Integer.toString(message.schemaVersion());
        Instant occurredAt = message.occurredAt();
        String occurredAtText = occurredAt.toString();

        addHeader(headers, RedpandaHeaders.EVENT_ID, messageIdText);
        addHeader(headers, RedpandaHeaders.EVENT_TYPE, message.eventType());
        addHeader(headers, RedpandaHeaders.SCHEMA_VERSION, schemaVersionText);
        addHeader(headers, RedpandaHeaders.OCCURRED_AT, occurredAtText);
        addHeader(headers, RedpandaHeaders.TRACE_ID, message.traceId());
        addHeader(headers, RedpandaHeaders.CONTENT_TYPE, message.contentType());
        return headers;
    }

    private void addHeader(Headers headers, String name, String value) {
        if (name == null || name.isBlank() || value == null || value.isBlank()) {
            return;
        }
        headers.remove(name);
        byte[] encoded = value.getBytes(StandardCharsets.UTF_8);
        headers.add(name, encoded);
    }
}
