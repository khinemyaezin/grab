package com.grab.redpanda.adapter;

import com.grab.redpanda.adapter.consumer.ConfiguredRedpandaMessageFilter;
import com.grab.redpanda.adapter.consumer.InboundMessageReader;
import com.grab.redpanda.adapter.consumer.RedpandaConsumerErrorHandlerFactory;
import com.grab.redpanda.adapter.consumer.RedpandaConsumerListener;
import com.grab.redpanda.adapter.consumer.RedpandaMessageFilter;
import com.grab.redpanda.adapter.consumer.RedpandaMessageHandler;
import com.grab.redpanda.adapter.exception.InvalidRedpandaMessageException;
import com.grab.redpanda.adapter.message.RedpandaHeaders;
import com.grab.redpanda.adapter.message.RedpandaInboundMessage;
import com.grab.redpanda.adapter.message.RedpandaOutboundMessage;
import com.grab.redpanda.adapter.publisher.KafkaTemplateRedpandaPublisher;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.MockConsumer;
import org.apache.kafka.clients.consumer.OffsetResetStrategy;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.errors.TimeoutException;
import org.apache.kafka.common.header.Header;
import org.apache.kafka.common.header.Headers;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.apache.kafka.common.record.TimestampType;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.SendResult;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RedpandaIntegrationEventFlowTest {

    private static final String SHARED_TOPIC = "grab.events.v1";
    private static final String GROUP_ID = "grab.channel.events.v1";
    private static final String DLT_TOPIC = SHARED_TOPIC + "." + GROUP_ID + ".dlt";
    private static final String SAMPLE_EVENT_TYPE = "merchandising.catalog.product-published-to-channel";

    @Test
    void publishesOutboundMessageWithHeadersAndConsumesIntoApplicationHandler() {
        RecordingStringKafkaTemplate stringTemplate = new RecordingStringKafkaTemplate();
        KafkaTemplateRedpandaPublisher publisher = new KafkaTemplateRedpandaPublisher(
                stringTemplate,
                SHARED_TOPIC,
                Duration.ofSeconds(5)
        );

        UUID messageId = UUID.randomUUID();
        Instant occurredAt = Instant.parse("2026-12-01T12:00:00Z");
        Map<String, String> customHeaders = Map.of("x-producer", "merchandising");
        RedpandaOutboundMessage outboundMessage = new RedpandaOutboundMessage(
                messageId,
                SAMPLE_EVENT_TYPE,
                1,
                "variant-1",
                occurredAt,
                "trace-123",
                RedpandaHeaders.JSON_CONTENT_TYPE,
                customHeaders,
                "{\"variantId\":\"variant-1\"}"
        );

        publisher.publish(outboundMessage);

        List<ProducerRecord<String, String>> sentRecords = stringTemplate.sentRecords();
        assertThat(sentRecords).hasSize(1);
        ProducerRecord<String, String> produced = sentRecords.get(0);
        assertThat(produced.topic()).isEqualTo(SHARED_TOPIC);
        assertThat(produced.key()).isEqualTo("variant-1");
        assertThat(headerValue(produced.headers(), RedpandaHeaders.EVENT_ID)).isEqualTo(messageId.toString());
        assertThat(headerValue(produced.headers(), RedpandaHeaders.EVENT_TYPE)).isEqualTo(SAMPLE_EVENT_TYPE);
        assertThat(headerValue(produced.headers(), RedpandaHeaders.SCHEMA_VERSION)).isEqualTo("1");
        assertThat(headerValue(produced.headers(), RedpandaHeaders.TRACE_ID)).isEqualTo("trace-123");
        assertThat(headerValue(produced.headers(), "x-producer")).isEqualTo("merchandising");

        InboundMessageReader reader = new InboundMessageReader(Duration.ofDays(7), Clock.systemUTC());
        RedpandaMessageFilter filter = new ConfiguredRedpandaMessageFilter(
                List.of(SAMPLE_EVENT_TYPE),
                List.of()
        );
        List<RedpandaInboundMessage> handledMessages = new ArrayList<>();
        RedpandaMessageHandler handler = handledMessages::add;
        RedpandaConsumerListener listener = new RedpandaConsumerListener(reader, filter, handler);

        ConsumerRecord<String, byte[]> consumed = toConsumerRecord(produced, 0L);
        AtomicBoolean acknowledged = new AtomicBoolean(false);
        listener.onMessage(consumed, () -> acknowledged.set(true));

        assertThat(acknowledged).isTrue();
        assertThat(handledMessages).hasSize(1);
        RedpandaInboundMessage inbound = handledMessages.get(0);
        assertThat(inbound.messageId()).isEqualTo(messageId);
        assertThat(inbound.eventType()).isEqualTo(SAMPLE_EVENT_TYPE);
        assertThat(inbound.schemaVersion()).isEqualTo(1);
        assertThat(inbound.partitionKey()).isEqualTo("variant-1");
        assertThat(inbound.occurredAt()).isEqualTo(occurredAt);
        assertThat(inbound.traceId()).isEqualTo("trace-123");
        assertThat(inbound.payload()).isEqualTo("{\"variantId\":\"variant-1\"}");
        assertThat(inbound.headers().get("x-producer")).isEqualTo("merchandising");
    }

    @Test
    void publishesNotificationDirectlyToExplicitTopic() {
        RecordingStringKafkaTemplate stringTemplate = new RecordingStringKafkaTemplate();
        KafkaTemplateRedpandaPublisher publisher = new KafkaTemplateRedpandaPublisher(
                stringTemplate,
                SHARED_TOPIC,
                Duration.ofSeconds(5)
        );
        RedpandaOutboundMessage notification = new RedpandaOutboundMessage(
                UUID.randomUUID(),
                "notification.email.order-confirmed",
                1,
                "user-42",
                Instant.now(),
                "trace-notif-1",
                "{\"userId\":\"user-42\"}"
        );

        publisher.publish("grab.notifications.v1", notification);

        List<ProducerRecord<String, String>> sentRecords = stringTemplate.sentRecords();
        assertThat(sentRecords).hasSize(1);
        ProducerRecord<String, String> produced = sentRecords.get(0);
        assertThat(produced.topic()).isEqualTo("grab.notifications.v1");
        assertThat(produced.key()).isEqualTo("user-42");
        assertThat(headerValue(produced.headers(), RedpandaHeaders.EVENT_TYPE))
                .isEqualTo("notification.email.order-confirmed");
    }

    @Test
    void normalizesBlankPartitionKeyToNull() {
        RedpandaOutboundMessage outboundMessage = new RedpandaOutboundMessage(
                UUID.randomUUID(),
                SAMPLE_EVENT_TYPE,
                1,
                "   ",
                Instant.now(),
                null,
                "{\"ok\":true}"
        );

        assertThat(outboundMessage.partitionKey()).isNull();
    }

    @Test
    void propagatesAsyncAndSyncBrokerSendFailuresOnPublish() {
        FailingStringKafkaTemplate asyncFailingTemplate = new FailingStringKafkaTemplate(false);
        KafkaTemplateRedpandaPublisher asyncPublisher = new KafkaTemplateRedpandaPublisher(
                asyncFailingTemplate,
                SHARED_TOPIC,
                Duration.ofSeconds(1)
        );
        FailingStringKafkaTemplate syncFailingTemplate = new FailingStringKafkaTemplate(true);
        KafkaTemplateRedpandaPublisher syncPublisher = new KafkaTemplateRedpandaPublisher(
                syncFailingTemplate,
                SHARED_TOPIC,
                Duration.ofSeconds(1)
        );

        RedpandaOutboundMessage message = new RedpandaOutboundMessage(
                UUID.randomUUID(),
                SAMPLE_EVENT_TYPE,
                1,
                "variant-2",
                Instant.now(),
                "trace-fail",
                "{\"variantId\":\"variant-2\"}"
        );

        assertThatThrownBy(() -> asyncPublisher.publish(message))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Failed to publish message to Redpanda");
        assertThatThrownBy(() -> syncPublisher.publish(message))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Failed to publish message to Redpanda");
    }

    @Test
    void wildcardSubscriptionRespectsIgnoredEventsAndRejectsInvalidRuleSyntax() {
        RedpandaMessageFilter filter = new ConfiguredRedpandaMessageFilter(
                List.of("*"),
                List.of("account.customer.registered", SAMPLE_EVENT_TYPE + ":2")
        );

        assertThat(filter.evaluate(SAMPLE_EVENT_TYPE, 1)).isEqualTo(RedpandaMessageFilter.FilterDecision.ACCEPT);
        assertThat(filter.evaluate(SAMPLE_EVENT_TYPE, 2)).isEqualTo(RedpandaMessageFilter.FilterDecision.SKIP);
        assertThat(filter.evaluate("account.customer.registered", 1))
                .isEqualTo(RedpandaMessageFilter.FilterDecision.SKIP);

        assertThatThrownBy(() -> new ConfiguredRedpandaMessageFilter(List.of("foo:v1"), List.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid event rule");
        assertThatThrownBy(() -> new ConfiguredRedpandaMessageFilter(List.of("foo:0"), List.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("positive");
    }

    @Test
    void skipsOldIgnoredMessagesWithoutSendingToDeadLetterTopic() {
        Instant fixedNow = Instant.parse("2026-12-20T00:00:00Z");
        Clock fixedClock = Clock.fixed(fixedNow, ZoneOffset.UTC);
        InboundMessageReader reader = new InboundMessageReader(Duration.ofDays(7), fixedClock);
        RedpandaMessageFilter filter = new ConfiguredRedpandaMessageFilter(
                List.of(SAMPLE_EVENT_TYPE),
                List.of("account.customer.registered")
        );
        AtomicInteger handledCount = new AtomicInteger(0);
        RedpandaMessageHandler handler = message -> handledCount.incrementAndGet();
        RedpandaConsumerListener listener = new RedpandaConsumerListener(reader, filter, handler);

        Instant oldOccurredAt = Instant.parse("2026-12-01T00:00:00Z");
        ConsumerRecord<String, byte[]> oldIgnoredRecord = buildRawRecord(
                "account.customer.registered",
                1,
                oldOccurredAt,
                "{}".getBytes(StandardCharsets.UTF_8),
                0L
        );
        AtomicBoolean acknowledged = new AtomicBoolean(false);
        listener.onMessage(oldIgnoredRecord, () -> acknowledged.set(true));

        assertThat(acknowledged).isTrue();
        assertThat(handledCount.get()).isZero();
    }

    @Test
    void skipsIgnoredMessagesAndRoutesRejectedOrExhaustedToDeadLetterTopic() {
        InboundMessageReader reader = new InboundMessageReader(Duration.ofDays(7), Clock.systemUTC());
        RedpandaMessageFilter filter = new ConfiguredRedpandaMessageFilter(
                List.of(SAMPLE_EVENT_TYPE + ":1"),
                List.of("account.customer.registered")
        );

        AtomicInteger handlerAttempts = new AtomicInteger(0);
        RedpandaMessageHandler failingHandler = message -> {
            handlerAttempts.incrementAndGet();
            throw new IllegalStateException("Downstream failure");
        };
        RedpandaConsumerListener listener = new RedpandaConsumerListener(reader, filter, failingHandler);

        RecordingBytesKafkaTemplate dltTemplate = new RecordingBytesKafkaTemplate();
        DefaultErrorHandler errorHandler = RedpandaConsumerErrorHandlerFactory.create(
                dltTemplate,
                DLT_TOPIC,
                GROUP_ID,
                2,
                Duration.ofMillis(1),
                Duration.ofSeconds(5)
        );
        MockConsumer<String, byte[]> kafkaConsumer = new MockConsumer<>(OffsetResetStrategy.EARLIEST);

        byte[] ignoredPayload = "{\"customerId\":\"c-1\"}".getBytes(StandardCharsets.UTF_8);
        ConsumerRecord<String, byte[]> ignoredRecord = buildRawRecord(
                "account.customer.registered",
                1,
                Instant.now(),
                ignoredPayload,
                0L
        );
        AtomicBoolean ignoredAcked = new AtomicBoolean(false);
        listener.onMessage(ignoredRecord, () -> ignoredAcked.set(true));
        assertThat(ignoredAcked).isTrue();
        assertThat(handlerAttempts.get()).isZero();

        byte[] unknownPayload = "{\"x\":1}".getBytes(StandardCharsets.UTF_8);
        ConsumerRecord<String, byte[]> unknownRecord = buildRawRecord(
                "unknown.event.type",
                1,
                Instant.now(),
                unknownPayload,
                1L
        );
        boolean unknownHandled = invokeWithErrorHandler(listener, errorHandler, kafkaConsumer, unknownRecord, 1);
        assertThat(unknownHandled).isTrue();

        byte[] unsupportedVersionPayload = "{\"variantId\":\"v1\"}".getBytes(StandardCharsets.UTF_8);
        ConsumerRecord<String, byte[]> unsupportedRecord = buildRawRecord(
                SAMPLE_EVENT_TYPE,
                2,
                Instant.now(),
                unsupportedVersionPayload,
                2L
        );
        boolean unsupportedHandled = invokeWithErrorHandler(listener, errorHandler, kafkaConsumer, unsupportedRecord, 1);
        assertThat(unsupportedHandled).isTrue();

        byte[] validPayload = "{\"variantId\":\"v-fail\"}".getBytes(StandardCharsets.UTF_8);
        ConsumerRecord<String, byte[]> transientRecord = buildRawRecord(
                SAMPLE_EVENT_TYPE,
                1,
                Instant.now(),
                validPayload,
                3L
        );
        boolean transientHandled = invokeWithErrorHandler(listener, errorHandler, kafkaConsumer, transientRecord, 3);
        assertThat(transientHandled).isTrue();
        assertThat(handlerAttempts.get()).isEqualTo(3);

        List<ProducerRecord<String, byte[]>> sentToDlt = dltTemplate.sentRecords();
        assertThat(sentToDlt).hasSize(3);
        for (ProducerRecord<String, byte[]> dltRecord : sentToDlt) {
            assertThat(dltRecord.topic()).isEqualTo(DLT_TOPIC);
            assertThat(headerValue(dltRecord.headers(), RedpandaHeaders.FAILED_CONSUMER_GROUP)).isEqualTo(GROUP_ID);
        }
        assertThat(headerValue(sentToDlt.get(0).headers(), RedpandaHeaders.FAILURE_CLASSIFICATION))
                .isEqualTo("NON_RETRYABLE");
        assertThat(headerValue(sentToDlt.get(1).headers(), RedpandaHeaders.FAILURE_CLASSIFICATION))
                .isEqualTo("NON_RETRYABLE");
        assertThat(headerValue(sentToDlt.get(2).headers(), RedpandaHeaders.FAILURE_CLASSIFICATION))
                .isEqualTo("RETRY_EXHAUSTED");

        kafkaConsumer.close();
    }

    @Test
    void rejectsExpiredMalformedOrInvalidUtf8InboundMessages() {
        Instant fixedNow = Instant.parse("2026-12-10T00:00:00Z");
        Clock fixedClock = Clock.fixed(fixedNow, ZoneOffset.UTC);
        InboundMessageReader reader = new InboundMessageReader(Duration.ofDays(7), fixedClock);

        Instant oldTimestamp = Instant.parse("2026-12-01T00:00:00Z");
        ConsumerRecord<String, byte[]> expiredRecord = buildRawRecord(
                SAMPLE_EVENT_TYPE,
                1,
                oldTimestamp,
                "{}".getBytes(StandardCharsets.UTF_8),
                0L
        );

        assertThatThrownBy(() -> reader.read(expiredRecord))
                .isInstanceOf(InvalidRedpandaMessageException.class)
                .hasMessageContaining("replay window");

        byte[] payload = "{}".getBytes(StandardCharsets.UTF_8);
        ConsumerRecord<String, byte[]> missingHeaderRecord = new ConsumerRecord<>(
                SHARED_TOPIC,
                0,
                1L,
                fixedNow.toEpochMilli(),
                TimestampType.CREATE_TIME,
                0,
                payload.length,
                "key-1",
                payload,
                new RecordHeaders(),
                Optional.empty()
        );

        assertThatThrownBy(() -> reader.read(missingHeaderRecord))
                .isInstanceOf(InvalidRedpandaMessageException.class)
                .hasMessageContaining("Missing required header");

        byte[] invalidUtf8 = new byte[]{(byte) 0xFF, (byte) 0xFE};
        ConsumerRecord<String, byte[]> invalidUtf8Record = buildRawRecord(
                SAMPLE_EVENT_TYPE,
                1,
                fixedNow,
                invalidUtf8,
                2L
        );

        assertThatThrownBy(() -> reader.read(invalidUtf8Record))
                .isInstanceOf(InvalidRedpandaMessageException.class)
                .hasMessageContaining("UTF-8");
    }

    private boolean invokeWithErrorHandler(
            RedpandaConsumerListener listener,
            DefaultErrorHandler errorHandler,
            MockConsumer<String, byte[]> kafkaConsumer,
            ConsumerRecord<String, byte[]> record,
            int maxAttempts
    ) {
        for (int attempt = 0; attempt < maxAttempts; attempt++) {
            try {
                listener.onMessage(record, () -> {});
                return false;
            } catch (Exception exception) {
                boolean handled = errorHandler.handleOne(exception, record, kafkaConsumer, null);
                if (handled) {
                    return true;
                }
            }
        }
        return false;
    }

    private ConsumerRecord<String, byte[]> toConsumerRecord(ProducerRecord<String, String> produced, long offset) {
        String value = produced.value();
        byte[] payloadBytes = value == null ? new byte[0] : value.getBytes(StandardCharsets.UTF_8);
        return new ConsumerRecord<>(
                produced.topic(),
                0,
                offset,
                produced.timestamp(),
                TimestampType.CREATE_TIME,
                0,
                payloadBytes.length,
                produced.key(),
                payloadBytes,
                produced.headers(),
                Optional.empty()
        );
    }

    private ConsumerRecord<String, byte[]> buildRawRecord(
            String eventType,
            int schemaVersion,
            Instant occurredAt,
            byte[] payload,
            long offset
    ) {
        Headers headers = new RecordHeaders();
        String eventId = UUID.randomUUID().toString();
        String occurredAtText = occurredAt.toString();
        headers.add(RedpandaHeaders.EVENT_ID, eventId.getBytes(StandardCharsets.UTF_8));
        headers.add(RedpandaHeaders.EVENT_TYPE, eventType.getBytes(StandardCharsets.UTF_8));
        headers.add(RedpandaHeaders.SCHEMA_VERSION, Integer.toString(schemaVersion).getBytes(StandardCharsets.UTF_8));
        headers.add(RedpandaHeaders.OCCURRED_AT, occurredAtText.getBytes(StandardCharsets.UTF_8));
        headers.add(RedpandaHeaders.CONTENT_TYPE, RedpandaHeaders.JSON_CONTENT_TYPE.getBytes(StandardCharsets.UTF_8));
        return new ConsumerRecord<>(
                SHARED_TOPIC,
                0,
                offset,
                occurredAt.toEpochMilli(),
                TimestampType.CREATE_TIME,
                0,
                payload.length,
                "key-1",
                payload,
                headers,
                Optional.empty()
        );
    }

    private String headerValue(Headers headers, String name) {
        Header header = headers.lastHeader(name);
        if (header == null || header.value() == null) {
            return null;
        }
        return new String(header.value(), StandardCharsets.UTF_8);
    }

    static final class RecordingStringKafkaTemplate extends KafkaTemplate<String, String> {

        private final List<ProducerRecord<String, String>> sent = new ArrayList<>();

        @SuppressWarnings("unchecked")
        RecordingStringKafkaTemplate() {
            super((ProducerFactory<String, String>) () -> null);
        }

        @Override
        public CompletableFuture<SendResult<String, String>> send(ProducerRecord<String, String> record) {
            sent.add(record);
            return CompletableFuture.completedFuture(null);
        }

        List<ProducerRecord<String, String>> sentRecords() {
            return sent;
        }
    }

    static final class FailingStringKafkaTemplate extends KafkaTemplate<String, String> {

        private final boolean throwSynchronously;

        @SuppressWarnings("unchecked")
        FailingStringKafkaTemplate(boolean throwSynchronously) {
            super((ProducerFactory<String, String>) () -> null);
            this.throwSynchronously = throwSynchronously;
        }

        @Override
        public CompletableFuture<SendResult<String, String>> send(ProducerRecord<String, String> record) {
            if (throwSynchronously) {
                throw new TimeoutException("Metadata timeout");
            }
            CompletableFuture<SendResult<String, String>> failed = new CompletableFuture<>();
            failed.completeExceptionally(new RuntimeException("Broker unavailable"));
            return failed;
        }
    }

    static final class RecordingBytesKafkaTemplate extends KafkaTemplate<String, byte[]> {

        private final List<ProducerRecord<String, byte[]>> sent = new ArrayList<>();

        @SuppressWarnings("unchecked")
        RecordingBytesKafkaTemplate() {
            super((ProducerFactory<String, byte[]>) () -> null);
        }

        @Override
        public CompletableFuture<SendResult<String, byte[]>> send(ProducerRecord<String, byte[]> record) {
            sent.add(record);
            return CompletableFuture.completedFuture(null);
        }

        List<ProducerRecord<String, byte[]>> sentRecords() {
            return sent;
        }
    }
}
