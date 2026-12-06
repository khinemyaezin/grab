package com.grab.workflow.infrastructure.service;

import com.grab.framework.domain.Event;
import com.grab.framework.event.DomainEventProducer;
import com.grab.workflow.infrastructure.event.WorkflowTaskDispatchEvent;
import com.grab.workflow.infrastructure.serialization.JacksonWorkflowPayloadCodec;
import io.workflow.domain.engine.message.WorkflowDispatch;
import io.workflow.domain.participant.contract.WorkflowTaskDispatchMessage;
import io.workflow.domain.runtime.spi.dispatch.WorkflowDispatchPublisher;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class OutboxWorkflowDispatchPublisher implements WorkflowDispatchPublisher {

    private final DomainEventProducer domainEventProducer;
    private final JacksonWorkflowPayloadCodec payloadCodec;

    public OutboxWorkflowDispatchPublisher(
            DomainEventProducer domainEventProducer,
            JacksonWorkflowPayloadCodec payloadCodec
    ) {
        this.domainEventProducer = Objects.requireNonNull(domainEventProducer, "domainEventProducer");
        this.payloadCodec = Objects.requireNonNull(payloadCodec, "payloadCodec");
    }

    @Override
    public void publish(String executionId, List<WorkflowDispatch> dispatches) {
        Objects.requireNonNull(executionId, "executionId");
        Objects.requireNonNull(dispatches, "dispatches");
        if (dispatches.isEmpty()) {
            return;
        }
        List<Event> events = new ArrayList<>();
        for (WorkflowDispatch dispatch : dispatches) {
            Event event = toEvent(executionId, dispatch);
            events.add(event);
        }
        domainEventProducer.produce("workflow", executionId, events);
    }

    private Event toEvent(String executionId, WorkflowDispatch dispatch) {
        String payloadJson = payloadCodec.writeTyped(dispatch.input());
        WorkflowTaskDispatchMessage message = new WorkflowTaskDispatchMessage(
                dispatch.callerScope(),
                dispatch.definitionName(),
                dispatch.definitionVersion(),
                dispatch.payloadVersion(),
                executionId,
                dispatch.nodeId(),
                dispatch.operation(),
                dispatch.logicalOperationId(),
                dispatch.attemptId(),
                dispatch.attempt(),
                dispatch.phase(),
                payloadJson
        );
        return WorkflowTaskDispatchEvent.fromMessage(message);
    }
}
