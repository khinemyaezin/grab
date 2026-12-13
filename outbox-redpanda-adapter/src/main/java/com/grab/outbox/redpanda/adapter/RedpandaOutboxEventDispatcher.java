package com.grab.outbox.redpanda.adapter;

import com.grab.framework.domain.Event;
import com.grab.framework.logger.slf4j.TraceContext;
import com.grab.framework.messaging.message.BrokerHeaders;
import com.grab.framework.messaging.message.BrokerOutboundMessage;
import com.grab.framework.messaging.publisher.MessageBrokerPublisher;
import com.grab.framework.outbox.OutboxDeliveryContext;
import com.grab.framework.outbox.OutboxDispatchMetadata;
import com.grab.framework.outbox.OutboxEventDispatcher;
import com.grab.framework.outbox.OutboxEventHeaders;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class RedpandaOutboxEventDispatcher implements OutboxEventDispatcher {

    private final MessageBrokerPublisher brokerPublisher;
    private final RedpandaEventContractRegistry contractRegistry;

    public RedpandaOutboxEventDispatcher(
            MessageBrokerPublisher brokerPublisher,
            RedpandaEventContractRegistry contractRegistry
    ) {
        this.brokerPublisher = Objects.requireNonNull(brokerPublisher, "brokerPublisher is required");
        this.contractRegistry = Objects.requireNonNull(contractRegistry, "contractRegistry is required");
    }

    @Override
    public void dispatch(Event event) {
        Objects.requireNonNull(event, "event is required");
        Class<? extends Event> eventClass = event.getClass();
        Optional<RedpandaEventContract<?>> match = contractRegistry.findByEventClass(eventClass);
        if (match.isEmpty()) {
            String eventClassName = eventClass.getName();
            throw new IllegalStateException("No registered Redpanda contract for eventClass=" + eventClassName);
        }

        RedpandaEventContract<?> contract = match.get();
        OutboxDispatchMetadata metadata = resolveMetadata(contract);
        BrokerOutboundMessage outboundMessage = toOutboundMessage(event, contract, metadata);
        brokerPublisher.publish(outboundMessage);
    }

    private OutboxDispatchMetadata resolveMetadata(RedpandaEventContract<?> contract) {
        Optional<OutboxDispatchMetadata> currentMetadata = OutboxDeliveryContext.currentMetadata();
        if (currentMetadata.isEmpty()) {
            String eventType = contract.eventType();
            throw new IllegalStateException("Outbox dispatch metadata is unavailable for eventType=" + eventType);
        }
        return currentMetadata.get();
    }

    private BrokerOutboundMessage toOutboundMessage(
            Event event,
            RedpandaEventContract<?> contract,
            OutboxDispatchMetadata metadata
    ) {
        UUID messageId = metadata.eventId();
        String eventType = contract.eventType();
        int schemaVersion = contract.schemaVersion();
        String partitionKey = resolvePartitionKey(event, contract, metadata);
        Instant occurredAt = metadata.occurredAt();
        String metadataHeaders = metadata.headers();
        String traceId = resolveTraceId(metadataHeaders);
        String actorHeader = OutboxEventHeaders.extractActor(metadataHeaders);
        Map<String, String> customHeaders = actorHeader == null || actorHeader.isBlank()
                ? Map.of()
                : Map.of(BrokerHeaders.ACTOR, actorHeader);
        String payload = metadata.payload();
        return new BrokerOutboundMessage(
                messageId,
                eventType,
                schemaVersion,
                partitionKey,
                occurredAt,
                traceId,
                BrokerHeaders.JSON_CONTENT_TYPE,
                customHeaders,
                payload
        );
    }

    private String resolvePartitionKey(
            Event event,
            RedpandaEventContract<?> contract,
            OutboxDispatchMetadata metadata
    ) {
        String extractedKey = contract.extractPartitionKey(event);
        if (extractedKey != null && !extractedKey.isBlank()) {
            return extractedKey;
        }
        String aggregateId = metadata.aggregateId();
        if (aggregateId == null || aggregateId.isBlank()) {
            return null;
        }
        return aggregateId.trim();
    }

    private String resolveTraceId(String metadataHeaders) {
        String headerTraceId = OutboxEventHeaders.extractTraceId(metadataHeaders);
        if (headerTraceId != null && !headerTraceId.isBlank()) {
            return headerTraceId.trim();
        }
        String contextTraceId = TraceContext.current();
        if (contextTraceId == null || contextTraceId.isBlank()) {
            return null;
        }
        return contextTraceId.trim();
    }
}
