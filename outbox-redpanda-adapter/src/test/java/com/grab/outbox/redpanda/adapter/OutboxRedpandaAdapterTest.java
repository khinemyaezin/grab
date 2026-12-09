package com.grab.outbox.redpanda.adapter;

import com.grab.framework.domain.Event;
import com.grab.framework.id.Id;
import com.grab.framework.id.impl.CommonId;
import com.grab.framework.logger.slf4j.TraceContext;
import com.grab.framework.outbox.OutboxDeliveryContext;
import com.grab.framework.outbox.OutboxDispatchMetadata;
import com.grab.framework.outbox.OutboxEventDispatcher;
import com.grab.framework.outbox.OutboxEventHeaders;
import com.grab.framework.messaging.consumer.BrokerMessageFilter;
import com.grab.framework.messaging.consumer.BrokerMessageHandler;
import com.grab.framework.messaging.exception.InvalidBrokerMessageException;
import com.grab.framework.messaging.exception.UnsupportedBrokerMessageException;
import com.grab.framework.messaging.message.BrokerHeaders;
import com.grab.framework.messaging.message.BrokerInboundMessage;
import com.grab.framework.messaging.message.BrokerOutboundMessage;
import com.grab.framework.messaging.publisher.MessageBrokerPublisher;
import com.grab.redpanda.adapter.config.RedpandaAdapterConfiguration;
import com.grab.redpanda.adapter.consumer.ConfiguredBrokerMessageFilter;
import com.grab.redpanda.adapter.consumer.InboundMessageReader;
import com.grab.redpanda.adapter.consumer.RedpandaConsumerListener;
import com.grab.redpanda.adapter.publisher.KafkaTemplateRedpandaPublisher;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.record.TimestampType;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.ConcurrentMessageListenerContainer;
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
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OutboxRedpandaAdapterTest {

    private static final String TOPIC = "grab.events.v1";
    private static final String PUBLIC_EVENT_TYPE = "merchandising.catalog.product-published-to-channel";

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    OutboxRedpandaAutoConfiguration.class,
                    RedpandaAdapterConfiguration.class
            ));

    @Test
    void autoConfiguresOutboxDispatcherAndMessageHandlerWhenGroupIdAndContractsAreProvided() {
        RedpandaEventContractContributor contributor = () -> List.of(
                RedpandaEventContract.of(PUBLIC_EVENT_TYPE, 1, PublicIntegrationEvent.class)
        );
        contextRunner
                .withPropertyValues(
                        "redpanda.enabled=true",
                        "spring.kafka.bootstrap-servers=localhost:19092",
                        "redpanda.topic=grab.events.v1",
                        "redpanda.consumer.group-id=grab.channel.events.v1",
                        "redpanda.consumer.auto-startup=false"
                )
                .withBean(RedpandaEventContractContributor.class, () -> contributor)
                .run(context -> {
                    assertThat(context.getBean(OutboxEventDispatcher.class))
                            .isInstanceOf(RedpandaOutboxEventDispatcher.class);
                    assertThat(context.getBean(BrokerMessageHandler.class))
                            .isInstanceOf(OutboxContextRedpandaMessageHandler.class);
                    assertThat(context.getBean(RedpandaEventContractRegistry.class)
                            .findByWireType(PUBLIC_EVENT_TYPE, 1)).isPresent();
                    assertThat(context).hasSingleBean(ConcurrentMessageListenerContainer.class);
                });
    }

    @Test
    void rejectsDuplicateEventClassOrWireTypeRegistrations() {
        RedpandaEventContract<PublicIntegrationEvent> first = RedpandaEventContract.of(
                PUBLIC_EVENT_TYPE,
                1,
                PublicIntegrationEvent.class
        );
        RedpandaEventContract<PublicIntegrationEvent> duplicateClass = RedpandaEventContract.of(
                "other.event.name",
                1,
                PublicIntegrationEvent.class
        );
        RedpandaEventContract<OtherPublicEvent> duplicateWire = RedpandaEventContract.of(
                PUBLIC_EVENT_TYPE,
                1,
                OtherPublicEvent.class
        );

        assertThatThrownBy(() -> new DefaultRedpandaEventContractRegistry(List.of(first, duplicateClass)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Duplicate Redpanda contract");
        assertThatThrownBy(() -> new DefaultRedpandaEventContractRegistry(List.of(first, duplicateWire)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Duplicate Redpanda contract");
    }

    @Test
    void publishesRegisteredContractsToRedpandaAndRejectsUnregisteredEvents() {
        List<BrokerOutboundMessage> brokerMessages = new ArrayList<>();
        MessageBrokerPublisher redpandaPublisher = new RecordingPublisher(brokerMessages);
        RedpandaEventContractRegistry registry = new DefaultRedpandaEventContractRegistry(List.of(
                RedpandaEventContract.of(
                        PUBLIC_EVENT_TYPE,
                        1,
                        PublicIntegrationEvent.class,
                        event -> "[\"catalog\",\"ProductVariant\",\"" + event.variantId() + "\"]"
                )
        ));
        RedpandaOutboxEventDispatcher dispatcher = new RedpandaOutboxEventDispatcher(
                redpandaPublisher,
                registry
        );

        UnregisteredEvent unregisteredEvent = new UnregisteredEvent("p-1");
        assertThatThrownBy(() -> dispatcher.dispatch(unregisteredEvent))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No registered Redpanda contract");
        assertThat(brokerMessages).isEmpty();

        UUID eventId = UUID.randomUUID();
        Instant occurredAt = Instant.parse("2026-12-01T14:00:00Z");
        String payload = "{\"variantId\":\"v-1\",\"salesChannelId\":\"sc-1\",\"entityId\":\"e-1\",\"occurredAt\":\"2026-12-01T14:00:00Z\"}";
        String headersJson = OutboxEventHeaders.mergeTraceId("{}", "trace-outbox-99");
        OutboxDispatchMetadata metadata = new OutboxDispatchMetadata(
                eventId,
                PublicIntegrationEvent.class.getName(),
                "ProductVariant",
                "v-1",
                1,
                occurredAt,
                payload,
                headersJson
        );
        PublicIntegrationEvent publicEvent = new PublicIntegrationEvent(
                "v-1",
                "sc-1",
                new CommonId("e-1"),
                occurredAt
        );

        OutboxDeliveryContext.run(metadata, () -> dispatcher.dispatch(publicEvent));

        assertThat(brokerMessages).hasSize(1);
        BrokerOutboundMessage outbound = brokerMessages.get(0);
        assertThat(outbound.messageId()).isEqualTo(eventId);
        assertThat(outbound.eventType()).isEqualTo(PUBLIC_EVENT_TYPE);
        assertThat(outbound.schemaVersion()).isEqualTo(1);
        assertThat(outbound.partitionKey()).isEqualTo("[\"catalog\",\"ProductVariant\",\"v-1\"]");
        assertThat(outbound.occurredAt()).isEqualTo(occurredAt);
        assertThat(outbound.traceId()).isEqualTo("trace-outbox-99");
        assertThat(outbound.payload()).isEqualTo(payload);
    }

    @Test
    void restoresOutboxDeliveryAndTraceContextAcrossFullOutboundToInboundFlow() {
        RecordingStringKafkaTemplate kafkaTemplate = new RecordingStringKafkaTemplate();
        KafkaTemplateRedpandaPublisher redpandaPublisher = new KafkaTemplateRedpandaPublisher(
                kafkaTemplate,
                TOPIC,
                Duration.ofSeconds(5)
        );
        RedpandaEventContractRegistry registry = new DefaultRedpandaEventContractRegistry(List.of(
                RedpandaEventContract.of(PUBLIC_EVENT_TYPE, 1, PublicIntegrationEvent.class)
        ));
        RedpandaOutboxEventDispatcher dispatcher = new RedpandaOutboxEventDispatcher(
                redpandaPublisher,
                registry
        );

        UUID eventId = UUID.randomUUID();
        Instant occurredAt = Instant.parse("2026-12-01T15:00:00Z");
        String payloadWithAdditiveField = "{\"variantId\":\"v-77\",\"salesChannelId\":\"sc-9\",\"entityId\":\"e-77\",\"occurredAt\":\"2026-12-01T15:00:00Z\",\"extraField\":\"ignored\"}";
        OutboxDispatchMetadata outboundMetadata = new OutboxDispatchMetadata(
                eventId,
                PublicIntegrationEvent.class.getName(),
                "ProductVariant",
                "v-77",
                1,
                occurredAt,
                payloadWithAdditiveField,
                "{}"
        );
        PublicIntegrationEvent publicEvent = new PublicIntegrationEvent(
                "v-77",
                "sc-9",
                new CommonId("e-77"),
                occurredAt
        );

        TraceContext.run("trace-roundtrip-1", () ->
                OutboxDeliveryContext.run(outboundMetadata, () -> dispatcher.dispatch(publicEvent))
        );

        ProducerRecord<String, String> produced = kafkaTemplate.sentRecords().get(0);
        byte[] payloadBytes = produced.value().getBytes(StandardCharsets.UTF_8);
        ConsumerRecord<String, byte[]> consumed = new ConsumerRecord<>(
                produced.topic(),
                0,
                42L,
                produced.timestamp(),
                TimestampType.CREATE_TIME,
                0,
                payloadBytes.length,
                produced.key(),
                payloadBytes,
                produced.headers(),
                Optional.empty()
        );

        AtomicReference<PublicIntegrationEvent> receivedEvent = new AtomicReference<>();
        AtomicReference<UUID> receivedOutboxEventId = new AtomicReference<>();
        AtomicReference<String> receivedTraceId = new AtomicReference<>();
        ApplicationEventPublisher springConsumerBus = published -> {
            receivedEvent.set((PublicIntegrationEvent) published);
            receivedOutboxEventId.set(OutboxDeliveryContext.currentEventId().orElse(null));
            receivedTraceId.set(TraceContext.current());
        };
        OutboxContextRedpandaMessageHandler messageHandler = new OutboxContextRedpandaMessageHandler(
                registry,
                springConsumerBus
        );
        Instant fixedNow = occurredAt.plusSeconds(30);
        Clock fixedClock = Clock.fixed(fixedNow, ZoneOffset.UTC);
        Duration replayWindow = Duration.ofDays(7);
        InboundMessageReader reader = new InboundMessageReader(replayWindow, fixedClock);
        BrokerMessageFilter filter = new ConfiguredBrokerMessageFilter(List.of(PUBLIC_EVENT_TYPE), List.of());
        RedpandaConsumerListener listener = new RedpandaConsumerListener(reader, filter, messageHandler);

        AtomicBoolean acknowledged = new AtomicBoolean(false);
        listener.onMessage(consumed, () -> acknowledged.set(true));

        assertThat(acknowledged).isTrue();
        assertThat(receivedEvent.get()).isEqualTo(publicEvent);
        assertThat(receivedOutboxEventId.get()).isEqualTo(eventId);
        assertThat(receivedTraceId.get()).isEqualTo("trace-roundtrip-1");
        assertThat(OutboxDeliveryContext.currentEventId()).isEmpty();
        assertThat(TraceContext.current()).isNull();
    }

    @Test
    void classifiesMalformedJsonAndUnregisteredWireTypesAsNonRetryable() {
        RedpandaEventContractRegistry registry = new DefaultRedpandaEventContractRegistry(List.of(
                RedpandaEventContract.of(PUBLIC_EVENT_TYPE, 1, PublicIntegrationEvent.class)
        ));
        OutboxContextRedpandaMessageHandler handler = new OutboxContextRedpandaMessageHandler(
                registry,
                event -> {}
        );

        BrokerInboundMessage malformedJson = new BrokerInboundMessage(
                UUID.randomUUID(),
                PUBLIC_EVENT_TYPE,
                1,
                "v-1",
                Instant.now(),
                null,
                BrokerHeaders.JSON_CONTENT_TYPE,
                Map.of(),
                "{not-json".getBytes(StandardCharsets.UTF_8),
                "{not-json",
                TOPIC,
                0,
                1L
        );
        BrokerInboundMessage unregistered = new BrokerInboundMessage(
                UUID.randomUUID(),
                "unknown.event",
                1,
                "v-1",
                Instant.now(),
                null,
                BrokerHeaders.JSON_CONTENT_TYPE,
                Map.of(),
                "{}".getBytes(StandardCharsets.UTF_8),
                "{}",
                TOPIC,
                0,
                2L
        );

        assertThatThrownBy(() -> handler.handle(malformedJson))
                .isInstanceOf(InvalidBrokerMessageException.class)
                .hasMessageContaining("deserialize");
        assertThatThrownBy(() -> handler.handle(unregistered))
                .isInstanceOf(UnsupportedBrokerMessageException.class)
                .hasMessageContaining("No registered Redpanda contract");
    }

    @Test
    void routesRegisteredEventsToRedpandaAndUnregisteredEventsToFallbackDispatcher() {
        List<BrokerOutboundMessage> brokerMessages = new ArrayList<>();
        MessageBrokerPublisher redpandaPublisher = new RecordingPublisher(brokerMessages);
        RedpandaEventContractRegistry registry = new DefaultRedpandaEventContractRegistry(List.of(
                RedpandaEventContract.of(PUBLIC_EVENT_TYPE, 1, PublicIntegrationEvent.class)
        ));
        RedpandaOutboxEventDispatcher redpandaDispatcher = new RedpandaOutboxEventDispatcher(
                redpandaPublisher,
                registry
        );
        List<Event> localDispatched = new ArrayList<>();
        OutboxEventDispatcher fallbackDispatcher = localDispatched::add;
        ContractRoutingOutboxEventDispatcher routingDispatcher = new ContractRoutingOutboxEventDispatcher(
                redpandaDispatcher,
                registry,
                fallbackDispatcher
        );

        UnregisteredEvent localEvent = new UnregisteredEvent("p-local");
        routingDispatcher.dispatch(localEvent);
        assertThat(localDispatched).containsExactly(localEvent);
        assertThat(brokerMessages).isEmpty();

        UUID eventId = UUID.randomUUID();
        Instant occurredAt = Instant.parse("2026-12-01T16:00:00Z");
        OutboxDispatchMetadata metadata = new OutboxDispatchMetadata(
                eventId,
                PublicIntegrationEvent.class.getName(),
                "ProductVariant",
                "v-9",
                1,
                occurredAt,
                "{}",
                "{}"
        );
        PublicIntegrationEvent publicEvent = new PublicIntegrationEvent(
                "v-9",
                "sc-1",
                new CommonId("e-9"),
                occurredAt
        );
        OutboxDeliveryContext.run(metadata, () -> routingDispatcher.dispatch(publicEvent));

        assertThat(localDispatched).hasSize(1);
        assertThat(brokerMessages).hasSize(1);
        assertThat(brokerMessages.get(0).messageId()).isEqualTo(eventId);
    }

    record UnregisteredEvent(String productId) implements Event {
    }

    record PublicIntegrationEvent(
            String variantId,
            String salesChannelId,
            Id entityId,
            Instant occurredAt
    ) implements Event {
    }

    record OtherPublicEvent(String id) implements Event {
    }

    private record RecordingPublisher(List<BrokerOutboundMessage> messages) implements MessageBrokerPublisher {

        @Override
        public void publish(BrokerOutboundMessage message) {
            messages.add(message);
        }

        @Override
        public void publish(String topic, BrokerOutboundMessage message) {
            messages.add(message);
        }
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
}
