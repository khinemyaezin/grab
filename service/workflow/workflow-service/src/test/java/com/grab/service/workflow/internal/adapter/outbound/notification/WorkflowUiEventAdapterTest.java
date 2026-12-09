package com.grab.service.workflow.internal.adapter.outbound.notification;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.grab.framework.logger.slf4j.TraceContext;
import com.grab.framework.messaging.message.BrokerHeaders;
import com.grab.framework.messaging.message.BrokerOutboundMessage;
import com.grab.framework.messaging.publisher.MessageBrokerPublisher;
import io.workflow.domain.core.status.ExecutionStatus;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.Executor;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class WorkflowUiEventAdapterTest {

    private static final String TOPIC = "grab.notifications.v1";

    @Test
    void publishesTerminalWorkflowEventWithTargetHeadersAndTraceId() throws Exception {
        MessageBrokerPublisher brokerPublisher = mock(MessageBrokerPublisher.class);
        ObjectMapper objectMapper = new ObjectMapper();
        Executor directExecutor = Runnable::run;
        Instant fixedNow = Instant.parse("2026-12-07T10:00:00Z");
        Clock fixedClock = Clock.fixed(fixedNow, ZoneOffset.UTC);

        WorkflowTerminalUiEventAdapter adapter = new WorkflowTerminalUiEventAdapter(
                providerOf(brokerPublisher),
                objectMapper,
                directExecutor,
                fixedClock,
                true,
                TOPIC
        );

        WorkflowTerminalTransitionEvent transitionEvent = new WorkflowTerminalTransitionEvent(
                "wf-123",
                "create-sellable-product",
                ExecutionStatus.COMPLETED,
                "user-42",
                "merchant-7",
                "idem-99",
                null,
                false
        );

        TraceContext.run("trace-wf-1", () -> adapter.onTerminalTransition(transitionEvent));

        ArgumentCaptor<BrokerOutboundMessage> messageCaptor = ArgumentCaptor.forClass(BrokerOutboundMessage.class);
        verify(brokerPublisher).publish(eq(TOPIC), messageCaptor.capture());

        BrokerOutboundMessage sent = messageCaptor.getValue();
        assertThat(sent.eventType()).isEqualTo(WorkflowTerminalUiEventAdapter.WIRE_EVENT_TYPE);
        assertThat(sent.schemaVersion()).isEqualTo(1);
        assertThat(sent.partitionKey()).isEqualTo("merchant-7:user-42");
        assertThat(sent.occurredAt()).isEqualTo(fixedNow);
        assertThat(sent.traceId()).isEqualTo("trace-wf-1");
        assertThat(sent.headers()).containsEntry(BrokerHeaders.TARGET_RECIPIENT_ID, "user-42");
        assertThat(sent.headers()).containsEntry(BrokerHeaders.TARGET_SCOPE_ID, "merchant-7");
        assertThat(sent.headers()).containsEntry(BrokerHeaders.EVENT_NAME, "workflow");

        WorkflowUiNotificationPayload decoded = objectMapper.readValue(
                sent.payload(),
                WorkflowUiNotificationPayload.class
        );
        assertThat(decoded.producerId()).isEqualTo("backend");
        assertThat(decoded.workflowId()).isEqualTo("wf-123");
        assertThat(decoded.workflowName()).isEqualTo("create-sellable-product");
        assertThat(decoded.status()).isEqualTo("COMPLETED");
        assertThat(decoded.idempotencyKey()).isEqualTo("idem-99");
        assertThat(decoded.partiallyApplied()).isFalse();
    }

    @Test
    void swallowsBestEffortBrokerFailuresAndSkipsWhenDisabledOrPublisherAbsent() {
        MessageBrokerPublisher failingPublisher = mock(MessageBrokerPublisher.class);
        doThrow(new IllegalStateException("Broker unavailable"))
                .when(failingPublisher)
                .publish(eq(TOPIC), any(BrokerOutboundMessage.class));

        WorkflowTerminalUiEventAdapter failingAdapter = new WorkflowTerminalUiEventAdapter(
                providerOf(failingPublisher),
                new ObjectMapper(),
                Runnable::run,
                Clock.systemUTC(),
                true,
                TOPIC
        );
        WorkflowTerminalTransitionEvent transitionEvent = new WorkflowTerminalTransitionEvent(
                "wf-err",
                "create-sellable-product",
                ExecutionStatus.FAILED,
                "user-1",
                "merchant-1",
                "idem-1",
                "downstream failed",
                true
        );

        assertThatCode(() -> failingAdapter.onTerminalTransition(transitionEvent))
                .doesNotThrowAnyException();

        MessageBrokerPublisher unusedPublisher = mock(MessageBrokerPublisher.class);
        WorkflowTerminalUiEventAdapter disabledAdapter = new WorkflowTerminalUiEventAdapter(
                providerOf(unusedPublisher),
                new ObjectMapper(),
                Runnable::run,
                Clock.systemUTC(),
                false,
                TOPIC
        );
        disabledAdapter.onTerminalTransition(transitionEvent);
        verifyNoInteractions(unusedPublisher);
    }

    private static ObjectProvider<MessageBrokerPublisher> providerOf(MessageBrokerPublisher publisher) {
        return new ObjectProvider<>() {
            @Override
            public MessageBrokerPublisher getObject(Object... args) {
                return publisher;
            }

            @Override
            public MessageBrokerPublisher getIfAvailable() {
                return publisher;
            }

            @Override
            public MessageBrokerPublisher getIfUnique() {
                return publisher;
            }

            @Override
            public MessageBrokerPublisher getObject() {
                return publisher;
            }

            @Override
            public Stream<MessageBrokerPublisher> orderedStream() {
                return publisher == null ? Stream.empty() : Stream.of(publisher);
            }
        };
    }
}
