package com.grab.redpanda.adapter.consumer;

import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.framework.messaging.exception.NonRetryableBrokerMessageException;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.header.Headers;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.springframework.core.convert.ConversionException;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.listener.ConsumerRecordRecoverer;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.DeserializationException;
import org.springframework.messaging.converter.MessageConversionException;
import org.springframework.messaging.handler.invocation.MethodArgumentResolutionException;
import org.springframework.util.backoff.FixedBackOff;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Objects;
import java.util.function.BiFunction;

public final class RedpandaConsumerErrorHandlerFactory {

    private static final Logger log = Loggers.getLogger(RedpandaConsumerErrorHandlerFactory.class);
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
        errorHandler.addNotRetryableExceptions(NonRetryableBrokerMessageException.class);
        errorHandler.setCommitRecovered(true);
        errorHandler.setAckAfterHandle(true);
        return errorHandler;
    }

    public static DefaultErrorHandler createBroadcastErrorHandler() {
        ConsumerRecordRecoverer logAndSkipRecoverer = (record, exception) -> {
            String topic = record.topic();
            int partition = record.partition();
            long offset = record.offset();
            log.warn(
                    "Skipping failed broadcast Redpanda record topic={} partition={} offset={}",
                    topic,
                    partition,
                    offset,
                    exception
            );
        };
        FixedBackOff noRetryBackOff = new FixedBackOff(0L, 0L);
        DefaultErrorHandler errorHandler = new DefaultErrorHandler(logAndSkipRecoverer, noRetryBackOff);
        errorHandler.addNotRetryableExceptions(NonRetryableBrokerMessageException.class);
        errorHandler.setCommitRecovered(false);
        errorHandler.setAckAfterHandle(false);
        return errorHandler;
    }

    private static Headers buildFailureHeaders(String consumerGroupId, Exception exception) {
        Headers headers = new RecordHeaders();
        byte[] groupBytes = consumerGroupId.getBytes(StandardCharsets.UTF_8);
        headers.add(RedpandaDeadLetterHeaders.FAILED_CONSUMER_GROUP, groupBytes);
        String classification = classifyException(exception);
        byte[] classificationBytes = classification.getBytes(StandardCharsets.UTF_8);
        headers.add(RedpandaDeadLetterHeaders.FAILURE_CLASSIFICATION, classificationBytes);
        return headers;
    }

    private static String classifyException(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (isNonRetryable(current)) {
                return CLASSIFICATION_NON_RETRYABLE;
            }
            current = current.getCause();
        }
        return CLASSIFICATION_RETRY_EXHAUSTED;
    }

    private static boolean isNonRetryable(Throwable throwable) {
        return throwable instanceof NonRetryableBrokerMessageException
                || throwable instanceof DeserializationException
                || throwable instanceof MessageConversionException
                || throwable instanceof ConversionException
                || throwable instanceof MethodArgumentResolutionException
                || throwable instanceof NoSuchMethodException
                || throwable instanceof ClassCastException;
    }
}
