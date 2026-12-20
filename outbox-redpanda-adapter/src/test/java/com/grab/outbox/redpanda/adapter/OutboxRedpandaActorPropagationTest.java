package com.grab.outbox.redpanda.adapter;

import com.grab.framework.domain.Event;
import com.grab.framework.messaging.consumer.BrokerActorContextRunner;
import com.grab.framework.messaging.message.BrokerHeaders;
import com.grab.framework.messaging.message.BrokerInboundMessage;
import com.grab.framework.messaging.message.BrokerOutboundMessage;
import com.grab.framework.messaging.publisher.MessageBrokerPublisher;
import com.grab.framework.outbox.OutboxDeliveryContext;
import com.grab.framework.outbox.OutboxDispatchMetadata;
import com.grab.framework.outbox.OutboxEventHeaders;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class OutboxRedpandaActorPropagationTest {

    private static final String EVENT_TYPE = "merchandising.inventory.location-created";

    @Test
    void dispatchesAndRestoresActorHeaderBetweenOutboxAndMessageHandler() {
        List<BrokerOutboundMessage> published = new ArrayList<>();
        MessageBrokerPublisher brokerPublisher = new MessageBrokerPublisher() {
            @Override
            public void publish(BrokerOutboundMessage message) {
                published.add(message);
            }

            @Override
            public void publish(String topic, BrokerOutboundMessage message) {
                published.add(message);
            }
        };
        RedpandaEventContractRegistry registry = new DefaultRedpandaEventContractRegistry(List.of(
                RedpandaEventContract.of(EVENT_TYPE, 1, SampleEvent.class)
        ));
        RedpandaOutboxEventDispatcher dispatcher = new RedpandaOutboxEventDispatcher(brokerPublisher, registry);

        UUID eventId = UUID.randomUUID();
        String headers = OutboxEventHeaders.mergeActor("{}", "encoded-actor-123");
        OutboxDispatchMetadata metadata = new OutboxDispatchMetadata(
                eventId,
                SampleEvent.class.getName(),
                "loc-1",
                "loc-1",
                1,
                Instant.parse("2026-12-13T00:00:00Z"),
                "{\"id\":\"loc-1\"}",
                headers
        );

        OutboxDeliveryContext.run(metadata, () -> dispatcher.dispatch(new SampleEvent("loc-1")));

        assertThat(published).hasSize(1);
        BrokerOutboundMessage outbound = published.get(0);
        assertThat(outbound.headers().get(BrokerHeaders.ACTOR)).isEqualTo("encoded-actor-123");

        AtomicReference<String> observedActorHeader = new AtomicReference<>();
        AtomicReference<String> observedMetadataActor = new AtomicReference<>();
        BrokerActorContextRunner actorRunner = (encodedActor, action) -> {
            observedActorHeader.set(encodedActor);
            action.run();
        };
        ApplicationEventPublisher publisher = event -> {
            OutboxDispatchMetadata current = OutboxDeliveryContext.currentMetadata().orElseThrow();
            observedMetadataActor.set(OutboxEventHeaders.extractActor(current.headers()));
        };
        OutboxContextRedpandaMessageHandler handler = new OutboxContextRedpandaMessageHandler(
                registry,
                publisher,
                actorRunner
        );

        BrokerInboundMessage inbound = new BrokerInboundMessage(
                outbound.messageId(),
                outbound.eventType(),
                outbound.schemaVersion(),
                outbound.partitionKey(),
                outbound.occurredAt(),
                outbound.traceId(),
                outbound.contentType(),
                outbound.headers(),
                outbound.payload().getBytes(StandardCharsets.UTF_8),
                outbound.payload(),
                "grab.events.v1",
                0,
                1L
        );

        handler.handle(inbound);

        assertThat(observedActorHeader.get()).isEqualTo("encoded-actor-123");
        assertThat(observedMetadataActor.get()).isEqualTo("encoded-actor-123");
    }

    private record SampleEvent(String id) implements Event {
    }
}
