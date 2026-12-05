package com.grab.redpanda.adapter.publisher;

import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.redpanda.adapter.message.RedpandaHeaders;
import com.grab.redpanda.adapter.message.RedpandaOutboundMessage;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.Headers;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public final class KafkaTemplateRedpandaPublisher implements RedpandaPublisher {

    private static final Logger log = Loggers.getLogger(KafkaTemplateRedpandaPublisher.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final String defaultTopic;
    private final long sendTimeoutMs;

    public KafkaTemplateRedpandaPublisher(
            KafkaTemplate<String, String> kafkaTemplate,
            String defaultTopic,
            Duration sendTimeout
    ) {
        this.kafkaTemplate = Objects.requireNonNull(kafkaTemplate, "kafkaTemplate is required");
        this.defaultTopic = requireNonBlankTopic(defaultTopic);
        Objects.requireNonNull(sendTimeout, "sendTimeout is required");
        if (sendTimeout.isZero() || sendTimeout.isNegative()) {
            throw new IllegalArgumentException("sendTimeout must be positive");
        }
        this.sendTimeoutMs = sendTimeout.toMillis();
    }

    @Override
    public void publish(RedpandaOutboundMessage message) {
        publish(defaultTopic, message);
    }

    @Override
    public void publish(String topic, RedpandaOutboundMessage message) {
        String targetTopic = requireNonBlankTopic(topic);
        Objects.requireNonNull(message, "message is required");
        ProducerRecord<String, String> record = createRecord(targetTopic, message);
        UUID messageId = message.messageId();
        try {
            CompletableFuture<SendResult<String, String>> sendFuture = kafkaTemplate.send(record);
            sendFuture.get(sendTimeoutMs, TimeUnit.MILLISECONDS);
        } catch (InterruptedException exception) {
            Thread currentThread = Thread.currentThread();
            currentThread.interrupt();
            throw new IllegalStateException("Interrupted while publishing message to Redpanda", exception);
        } catch (ExecutionException | TimeoutException | RuntimeException exception) {
            log.warn("Redpanda publication failed for messageId={} topic={}", messageId, targetTopic, exception);
            throw new IllegalStateException("Failed to publish message to Redpanda", exception);
        }
    }

    private static String requireNonBlankTopic(String topic) {
        Objects.requireNonNull(topic, "topic is required");
        if (topic.isBlank()) {
            throw new IllegalArgumentException("topic must not be blank");
        }
        return topic.trim();
    }

    private ProducerRecord<String, String> createRecord(String targetTopic, RedpandaOutboundMessage message) {
        Headers headers = buildHeaders(message);
        Instant occurredAt = message.occurredAt();
        long timestamp = occurredAt.toEpochMilli();
        String partitionKey = message.partitionKey();
        String payload = message.payload();
        return new ProducerRecord<>(targetTopic, null, timestamp, partitionKey, payload, headers);
    }

    private Headers buildHeaders(RedpandaOutboundMessage message) {
        Headers headers = new RecordHeaders();
        Map<String, String> customHeaders = message.headers();
        for (Map.Entry<String, String> entry : customHeaders.entrySet()) {
            String headerName = entry.getKey();
            String headerValue = entry.getValue();
            addHeader(headers, headerName, headerValue);
        }

        UUID messageId = message.messageId();
        String messageIdText = messageId.toString();
        String eventType = message.eventType();
        int schemaVersion = message.schemaVersion();
        String schemaVersionText = Integer.toString(schemaVersion);
        Instant occurredAt = message.occurredAt();
        String occurredAtText = occurredAt.toString();
        String traceId = message.traceId();
        String contentType = message.contentType();

        addHeader(headers, RedpandaHeaders.EVENT_ID, messageIdText);
        addHeader(headers, RedpandaHeaders.EVENT_TYPE, eventType);
        addHeader(headers, RedpandaHeaders.SCHEMA_VERSION, schemaVersionText);
        addHeader(headers, RedpandaHeaders.OCCURRED_AT, occurredAtText);
        addHeader(headers, RedpandaHeaders.TRACE_ID, traceId);
        addHeader(headers, RedpandaHeaders.CONTENT_TYPE, contentType);
        return headers;
    }

    private void addHeader(Headers headers, String name, String value) {
        if (name == null || name.isBlank() || value == null || value.isBlank()) {
            return;
        }
        String normalizedName = name.trim();
        headers.remove(normalizedName);
        byte[] encoded = value.getBytes(StandardCharsets.UTF_8);
        headers.add(normalizedName, encoded);
    }
}
