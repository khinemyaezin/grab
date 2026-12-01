package com.grab.redpanda.adapter.publisher;

import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.redpanda.adapter.message.RedpandaOutboundMessage;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.time.Duration;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public final class KafkaTemplateRedpandaPublisher implements RedpandaPublisher {

    private static final Logger log = Loggers.getLogger(KafkaTemplateRedpandaPublisher.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ProducerRecordFactory recordFactory;
    private final String topic;
    private final long sendTimeoutMs;

    public KafkaTemplateRedpandaPublisher(
            KafkaTemplate<String, String> kafkaTemplate,
            ProducerRecordFactory recordFactory,
            String topic,
            Duration sendTimeout
    ) {
        this.kafkaTemplate = Objects.requireNonNull(kafkaTemplate, "kafkaTemplate is required");
        this.recordFactory = Objects.requireNonNull(recordFactory, "recordFactory is required");
        Objects.requireNonNull(topic, "topic is required");
        if (topic.isBlank()) {
            throw new IllegalArgumentException("topic must not be blank");
        }
        Objects.requireNonNull(sendTimeout, "sendTimeout is required");
        this.topic = topic.trim();
        this.sendTimeoutMs = sendTimeout.toMillis();
    }

    @Override
    public void publish(RedpandaOutboundMessage message) {
        Objects.requireNonNull(message, "message is required");
        ProducerRecord<String, String> record = recordFactory.create(topic, message);
        UUID messageId = message.messageId();
        CompletableFuture<SendResult<String, String>> sendFuture = kafkaTemplate.send(record);
        try {
            sendFuture.get(sendTimeoutMs, TimeUnit.MILLISECONDS);
        } catch (InterruptedException exception) {
            Thread currentThread = Thread.currentThread();
            currentThread.interrupt();
            throw new IllegalStateException("Interrupted while publishing message to Redpanda", exception);
        } catch (ExecutionException | TimeoutException exception) {
            log.warn("Redpanda publication failed for messageId={} topic={}", messageId, topic, exception);
            throw new IllegalStateException("Failed to publish message to Redpanda", exception);
        }
    }
}
