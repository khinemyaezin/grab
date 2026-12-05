package com.grab.redpanda.adapter.consumer;

import com.grab.redpanda.adapter.exception.NonRetryableRedpandaException;
import com.grab.redpanda.adapter.message.RedpandaHeaders;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.header.Headers;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Objects;
import java.util.function.BiFunction;

public final class RedpandaConsumerErrorHandlerFactory {

    private static final String CLASSIFICATION_NON_RETRYABLE = "NON_RETRYABLE";
    private static final String CLASSIFICATION_RETRY_EXHAUSTED = "RETRY_EXHAUSTED";

    private RedpandaConsumerErrorHandlerFactory() {
    }

    public static DefaultErrorHandler create(
            KafkaOperations<String, byte[]> deadLetterKafkaOperations,
            String deadLetterTopic,
            String consumerGroupId,
            int retryAttempts,
            Duration retryBackoff,
            Duration sendTimeout
    ) {
        Objects.requireNonNull(deadLetterKafkaOperations, "deadLetterKafkaOperations is required");
        Objects.requireNonNull(deadLetterTopic, "deadLetterTopic is required");
        if (deadLetterTopic.isBlank()) {
            throw new IllegalArgumentException("deadLetterTopic must not be blank");
        }
        Objects.requireNonNull(consumerGroupId, "consumerGroupId is required");
        if (consumerGroupId.isBlank()) {
            throw new IllegalArgumentException("consumerGroupId must not be blank");
        }
        if (retryAttempts < 0) {
            throw new IllegalArgumentException("retryAttempts must not be negative");
        }
        Objects.requireNonNull(retryBackoff, "retryBackoff is required");
        if (retryBackoff.isNegative()) {
            throw new IllegalArgumentException("retryBackoff must not be negative");
        }
        Objects.requireNonNull(sendTimeout, "sendTimeout is required");
        if (sendTimeout.isZero() || sendTimeout.isNegative()) {
            throw new IllegalArgumentException("sendTimeout must be positive");
        }

        String targetDeadLetterTopic = deadLetterTopic.trim();
        String normalizedGroupId = consumerGroupId.trim();
        BiFunction<ConsumerRecord<?, ?>, Exception, TopicPartition> destinationResolver =
                (record, exception) -> new TopicPartition(targetDeadLetterTopic, -1);

        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                deadLetterKafkaOperations,
                destinationResolver
        );
        recoverer.setFailIfSendResultIsError(true);
        recoverer.setWaitForSendResultTimeout(sendTimeout);
        recoverer.setVerifyPartition(false);
        recoverer.addHeadersFunction(
                (record, exception) -> buildFailureHeaders(normalizedGroupId, exception)
        );

        long backoffIntervalMs = retryBackoff.toMillis();
        FixedBackOff backOff = new FixedBackOff(backoffIntervalMs, retryAttempts);

        DefaultErrorHandler errorHandler = new DefaultErrorHandler(recoverer, backOff);
        errorHandler.addNotRetryableExceptions(NonRetryableRedpandaException.class);
        errorHandler.setCommitRecovered(true);
        errorHandler.setAckAfterHandle(true);
        return errorHandler;
    }

    private static Headers buildFailureHeaders(String consumerGroupId, Exception exception) {
        Headers headers = new RecordHeaders();
        byte[] groupBytes = consumerGroupId.getBytes(StandardCharsets.UTF_8);
        headers.add(RedpandaHeaders.FAILED_CONSUMER_GROUP, groupBytes);
        String classification = classifyException(exception);
        byte[] classificationBytes = classification.getBytes(StandardCharsets.UTF_8);
        headers.add(RedpandaHeaders.FAILURE_CLASSIFICATION, classificationBytes);
        return headers;
    }

    private static String classifyException(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof NonRetryableRedpandaException) {
                return CLASSIFICATION_NON_RETRYABLE;
            }
            current = current.getCause();
        }
        return CLASSIFICATION_RETRY_EXHAUSTED;
    }
}
