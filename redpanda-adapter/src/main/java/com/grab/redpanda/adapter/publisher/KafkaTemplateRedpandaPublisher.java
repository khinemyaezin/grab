package com.grab.redpanda.adapter.publisher;

import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.framework.messaging.message.BrokerHeaders;
import com.grab.framework.messaging.message.BrokerOutboundMessage;
import com.grab.framework.messaging.publisher.MessageBrokerPublisher;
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
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public final class KafkaTemplateRedpandaPublisher implements MessageBrokerPublisher {

    private static final Logger log = Loggers.getLogger(KafkaTemplateRedpandaPublisher.class);
    private static final Set<String> RESERVED_HEADERS = Set.of(
            BrokerHeaders.EVENT_ID,
            BrokerHeaders.EVENT_TYPE,
            BrokerHeaders.SCHEMA_VERSION,
            BrokerHeaders.OCCURRED_AT,
            BrokerHeaders.TRACE_ID,
            BrokerHeaders.CONTENT_TYPE
    );

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final String defaultTopic;
    private final long sendTimeoutNanos;

    public KafkaTemplateRedpandaPublisher(
            KafkaTemplate<String, String> kafkaTemplate,
            String defaultTopic,
            Duration sendTimeout
    ) {
        this.kafkaTemplate = Objects.requireNonNull(kafkaTemplate, "kafkaTemplate is required");
        this.defaultTopic = normalizeOptionalTopic(defaultTopic);
        Objects.requireNonNull(sendTimeout, "sendTimeout is required");
        if (sendTimeout.isZero() || sendTimeout.isNegative()) {
            throw new IllegalArgumentException("sendTimeout must be positive");
        }
        this.sendTimeoutNanos = sendTimeout.toNanos();
    }

    @Override
    public void publish(BrokerOutboundMessage message) {
        if (defaultTopic == null) {
            throw new IllegalStateException(
                    "Default Redpanda topic is not configured; set redpanda.topic or publish with an explicit topic"
            );
        }
        publish(defaultTopic, message);
    }

    @Override
    public void publish(String topic, BrokerOutboundMessage message) {
        String targetTopic = requireNonBlankTopic(topic);
        Objects.requireNonNull(message, "message is required");
        ProducerRecord<String, String> record = createRecord(targetTopic, message);
        UUID messageId = message.messageId();
        try {
            CompletableFuture<SendResult<String, String>> sendFuture = kafkaTemplate.send(record);
            sendFuture.get(sendTimeoutNanos, TimeUnit.NANOSECONDS);
        } catch (InterruptedException exception) {
            Thread currentThread = Thread.currentThread();
            currentThread.interrupt();
            log.warn("Redpanda publication interrupted for messageId={} topic={}", messageId, targetTopic, exception);
            throw new IllegalStateException("Interrupted while publishing message to Redpanda", exception);
        } catch (ExecutionException | TimeoutException | RuntimeException exception) {
            log.warn("Redpanda publication failed for messageId={} topic={}", messageId, targetTopic, exception);
            throw new IllegalStateException("Failed to publish message to Redpanda", exception);
        }
    }

    private static String normalizeOptionalTopic(String topic) {
        if (topic == null || topic.isBlank()) {
            return null;
        }
        return topic.trim();
    }

    private static String requireNonBlankTopic(String topic) {
        Objects.requireNonNull(topic, "topic is required");
        if (topic.isBlank()) {
            throw new IllegalArgumentException("topic must not be blank");
        }
        return topic.trim();
    }

    private ProducerRecord<String, String> createRecord(String targetTopic, BrokerOutboundMessage message) {
        Headers headers = buildHeaders(message);
        Instant occurredAt = message.occurredAt();
        long timestamp = occurredAt.toEpochMilli();
        String partitionKey = message.partitionKey();
        String payload = message.payload();
        return new ProducerRecord<>(targetTopic, null, timestamp, partitionKey, payload, headers);
    }

    private Headers buildHeaders(BrokerOutboundMessage message) {
        Headers headers = new RecordHeaders();
        Map<String, String> customHeaders = message.headers();
        for (Map.Entry<String, String> entry : customHeaders.entrySet()) {
            String headerName = entry.getKey();
            String headerValue = entry.getValue();
            if (headerName == null || headerName.isBlank()) {
                continue;
            }
            String normalizedName = headerName.trim();
            if (RESERVED_HEADERS.contains(normalizedName)) {
                continue;
            }
            addHeader(headers, normalizedName, headerValue);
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

        addHeader(headers, BrokerHeaders.EVENT_ID, messageIdText);
        addHeader(headers, BrokerHeaders.EVENT_TYPE, eventType);
        addHeader(headers, BrokerHeaders.SCHEMA_VERSION, schemaVersionText);
        addHeader(headers, BrokerHeaders.OCCURRED_AT, occurredAtText);
        addHeader(headers, BrokerHeaders.TRACE_ID, traceId);
        addHeader(headers, BrokerHeaders.CONTENT_TYPE, contentType);
        return headers;
    }

    private void addHeader(Headers headers, String name, String value) {
        if (name == null || name.isBlank()) {
            return;
        }
        String normalizedName = name.trim();
        headers.remove(normalizedName);
        if (value == null || value.isBlank()) {
            return;
        }
        String trimmedValue = value.trim();
        byte[] encoded = trimmedValue.getBytes(StandardCharsets.UTF_8);
        headers.add(normalizedName, encoded);
    }
}
