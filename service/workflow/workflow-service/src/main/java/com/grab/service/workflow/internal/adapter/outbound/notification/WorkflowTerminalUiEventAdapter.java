package com.grab.service.workflow.internal.adapter.outbound.notification;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.framework.logger.slf4j.TraceContext;
import com.grab.framework.messaging.message.BrokerHeaders;
import com.grab.framework.messaging.message.BrokerOutboundMessage;
import com.grab.framework.messaging.publisher.MessageBrokerPublisher;
import io.workflow.domain.core.status.ExecutionStatus;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.Executor;

@Component
public class WorkflowTerminalUiEventAdapter {

    private static final Logger log = Loggers.getLogger(WorkflowTerminalUiEventAdapter.class);
    public static final String WIRE_EVENT_TYPE = "workflow.terminal.ui-event";
    public static final String SSE_EVENT_NAME = "workflow";
    public static final String PRODUCER_ID = "backend";

    private final ObjectProvider<MessageBrokerPublisher> brokerPublisherProvider;
    private final ObjectMapper objectMapper;
    private final Executor executor;
    private final Clock clock;
    private final boolean enabled;
    private final String topic;

    public WorkflowTerminalUiEventAdapter(
            ObjectProvider<MessageBrokerPublisher> brokerPublisherProvider,
            ObjectMapper objectMapper,
            @Qualifier("workflowUiEventExecutor") Executor executor,
            Clock clock,
            @Value("${workflow.ui-events.enabled:true}") boolean enabled,
            @Value("${workflow.ui-events.topic:grab.notifications.v1}") String topic
    ) {
        this.brokerPublisherProvider = Objects.requireNonNull(
                brokerPublisherProvider,
                "brokerPublisherProvider is required"
        );
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper is required");
        this.executor = Objects.requireNonNull(executor, "executor is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
        this.enabled = enabled;
        this.topic = topic == null ? "" : topic.trim();
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onTerminalTransition(WorkflowTerminalTransitionEvent event) {
        Objects.requireNonNull(event, "event is required");
        if (!enabled || topic.isBlank()) {
            return;
        }
        MessageBrokerPublisher brokerPublisher = brokerPublisherProvider.getIfAvailable();
        if (brokerPublisher == null) {
            return;
        }
        String traceId = TraceContext.current();
        BrokerOutboundMessage outboundMessage = buildOutboundMessage(event, traceId);
        if (outboundMessage == null) {
            return;
        }
        String executionId = event.executionId();
        executor.execute(() -> publishSafely(brokerPublisher, outboundMessage, executionId));
    }

    private BrokerOutboundMessage buildOutboundMessage(WorkflowTerminalTransitionEvent event, String traceId) {
        ExecutionStatus status = event.status();
        String statusName = status.name();
        String executionId = event.executionId();
        String workflowName = event.workflowName();
        String idempotencyKey = event.idempotencyKey();
        String errorMessage = event.errorMessage();
        boolean partiallyApplied = event.partiallyApplied();
        WorkflowUiNotificationPayload payload = new WorkflowUiNotificationPayload(
                PRODUCER_ID,
                executionId,
                workflowName,
                statusName,
                idempotencyKey,
                errorMessage,
                partiallyApplied
        );
        String payloadJson = serializePayload(payload, executionId);
        if (payloadJson == null) {
            return null;
        }
        String recipientId = event.recipientId();
        String scopeId = event.scopeId();
        String partitionKey = buildPartitionKey(recipientId, scopeId);
        Map<String, String> headers = buildHeaders(recipientId, scopeId);
        UUID messageId = UUID.randomUUID();
        Instant occurredAt = clock.instant();
        return new BrokerOutboundMessage(
                messageId,
                WIRE_EVENT_TYPE,
                1,
                partitionKey,
                occurredAt,
                traceId,
                BrokerHeaders.JSON_CONTENT_TYPE,
                headers,
                payloadJson
        );
    }

    private String serializePayload(WorkflowUiNotificationPayload payload, String executionId) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException exception) {
            log.warn("Failed to serialize workflow UI event executionId={}", executionId, exception);
            return null;
        }
    }

    private void publishSafely(
            MessageBrokerPublisher brokerPublisher,
            BrokerOutboundMessage outboundMessage,
            String executionId
    ) {
        try {
            brokerPublisher.publish(topic, outboundMessage);
        } catch (RuntimeException exception) {
            log.warn(
                    "Failed to publish best-effort workflow UI event executionId={} topic={}",
                    executionId,
                    topic,
                    exception
            );
        }
    }

    private static String buildPartitionKey(String recipientId, String scopeId) {
        if (scopeId == null || scopeId.isBlank()) {
            return recipientId;
        }
        return scopeId + ":" + recipientId;
    }

    private static Map<String, String> buildHeaders(String recipientId, String scopeId) {
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put(BrokerHeaders.TARGET_RECIPIENT_ID, recipientId);
        if (scopeId != null && !scopeId.isBlank()) {
            headers.put(BrokerHeaders.TARGET_SCOPE_ID, scopeId);
        }
        headers.put(BrokerHeaders.EVENT_NAME, SSE_EVENT_NAME);
        return headers;
    }
}
