package com.grab.outbox.redpanda.adapter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.grab.framework.domain.Event;
import com.grab.framework.logger.slf4j.TraceContext;
import com.grab.framework.messaging.consumer.BrokerActorContextRunner;
import com.grab.framework.messaging.consumer.BrokerMessageHandler;
import com.grab.framework.messaging.exception.InvalidBrokerMessageException;
import com.grab.framework.messaging.exception.UnsupportedBrokerMessageException;
import com.grab.framework.messaging.message.BrokerHeaders;
import com.grab.framework.messaging.message.BrokerInboundMessage;
import com.grab.framework.outbox.JsonOutboxEventSerializer;
import com.grab.framework.outbox.OutboxDeliveryContext;
import com.grab.framework.outbox.OutboxDispatchMetadata;
import com.grab.framework.outbox.OutboxEventHeaders;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class OutboxContextRedpandaMessageHandler implements BrokerMessageHandler {

    private final RedpandaEventContractRegistry contractRegistry;
    private final ApplicationEventPublisher applicationEventPublisher;
    private final ObjectMapper objectMapper;
    private final BrokerActorContextRunner actorContextRunner;

    public OutboxContextRedpandaMessageHandler(
            RedpandaEventContractRegistry contractRegistry,
            ApplicationEventPublisher applicationEventPublisher
    ) {
        this(contractRegistry, applicationEventPublisher, createDefaultObjectMapper(), null);
    }

    public OutboxContextRedpandaMessageHandler(
            RedpandaEventContractRegistry contractRegistry,
            ApplicationEventPublisher applicationEventPublisher,
            ObjectMapper objectMapper
    ) {
        this(contractRegistry, applicationEventPublisher, objectMapper, null);
    }

    public OutboxContextRedpandaMessageHandler(
            RedpandaEventContractRegistry contractRegistry,
            ApplicationEventPublisher applicationEventPublisher,
            BrokerActorContextRunner actorContextRunner
    ) {
        this(contractRegistry, applicationEventPublisher, createDefaultObjectMapper(), actorContextRunner);
    }

    public OutboxContextRedpandaMessageHandler(
            RedpandaEventContractRegistry contractRegistry,
            ApplicationEventPublisher applicationEventPublisher,
            ObjectMapper objectMapper,
            BrokerActorContextRunner actorContextRunner
    ) {
        this.contractRegistry = Objects.requireNonNull(contractRegistry, "contractRegistry is required");
        this.applicationEventPublisher = Objects.requireNonNull(
                applicationEventPublisher,
                "applicationEventPublisher is required"
        );
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper is required");
        this.actorContextRunner = actorContextRunner;
    }

    @Override
    public void handle(BrokerInboundMessage message) {
        Objects.requireNonNull(message, "message is required");
        String eventType = message.eventType();
        int schemaVersion = message.schemaVersion();
        Optional<RedpandaEventContract<?>> match = contractRegistry.findByWireType(eventType, schemaVersion);
        if (match.isEmpty()) {
            throw new UnsupportedBrokerMessageException(
                    "No registered Redpanda contract for eventType=" + eventType + " schemaVersion=" + schemaVersion
            );
        }

        RedpandaEventContract<?> contract = match.get();
        Class<? extends Event> eventClass = contract.eventClass();
        String payload = message.payload();
        Event event = deserializeEvent(payload, eventClass, eventType);

        OutboxDispatchMetadata metadata = buildMetadata(message, eventClass);
        String traceId = message.traceId();
        Map<String, String> headers = message.headers();
        String encodedActor = headers.get(BrokerHeaders.ACTOR);
        Runnable dispatchAction = () -> OutboxDeliveryContext.run(
                metadata,
                () -> applicationEventPublisher.publishEvent(event)
        );
        Runnable actorScopedAction = actorContextRunner == null
                ? dispatchAction
                : () -> actorContextRunner.runWithActor(encodedActor, dispatchAction);
        if (traceId == null || traceId.isBlank()) {
            actorScopedAction.run();
            return;
        }
        TraceContext.run(traceId, actorScopedAction);
    }

    private Event deserializeEvent(String payload, Class<? extends Event> eventClass, String eventType) {
        try {
            return objectMapper.readValue(payload, eventClass);
        } catch (JsonProcessingException exception) {
            throw new InvalidBrokerMessageException(
                    "Failed to deserialize Redpanda payload for eventType=" + eventType,
                    exception
            );
        }
    }

    private OutboxDispatchMetadata buildMetadata(BrokerInboundMessage message, Class<? extends Event> eventClass) {
        UUID messageId = message.messageId();
        String eventClassName = eventClass.getName();
        String partitionKey = message.partitionKey();
        int schemaVersion = message.schemaVersion();
        Instant occurredAt = message.occurredAt();
        String payload = message.payload();
        String traceId = message.traceId();
        String withEventId = OutboxEventHeaders.mergeEventId(null, messageId);
        String withTraceId = OutboxEventHeaders.mergeTraceId(withEventId, traceId);
        Map<String, String> headers = message.headers();
        String encodedActor = headers.get(BrokerHeaders.ACTOR);
        String headersJson = OutboxEventHeaders.mergeActor(withTraceId, encodedActor);
        return new OutboxDispatchMetadata(
                messageId,
                eventClassName,
                null,
                partitionKey,
                schemaVersion,
                occurredAt,
                payload,
                headersJson
        );
    }

    private static ObjectMapper createDefaultObjectMapper() {
        JavaTimeModule javaTimeModule = new JavaTimeModule();
        JsonMapper.Builder builder = JsonMapper.builder();
        builder.addModule(javaTimeModule);
        ObjectMapper mapper = builder.build();
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        SimpleModule idModule = JsonOutboxEventSerializer.idModule();
        mapper.registerModule(idModule);
        return mapper;
    }
}
