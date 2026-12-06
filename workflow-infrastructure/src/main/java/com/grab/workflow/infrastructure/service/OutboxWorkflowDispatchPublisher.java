package com.grab.workflow.infrastructure.service;

import com.grab.framework.domain.Event;
import com.grab.framework.event.DomainEventProducer;
import com.grab.framework.workflow.WorkflowDispatch;
import com.grab.framework.workflow.WorkflowDispatchPublisher;
import com.grab.framework.workflow.WorkflowPayloadCodec;
import com.grab.framework.workflow.WorkflowTaskDispatchEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class OutboxWorkflowDispatchPublisher implements WorkflowDispatchPublisher {

    private final DomainEventProducer domainEventProducer;
    private final WorkflowPayloadCodec payloadCodec;

    public OutboxWorkflowDispatchPublisher(
            DomainEventProducer domainEventProducer,
            WorkflowPayloadCodec payloadCodec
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
        return new WorkflowTaskDispatchEvent(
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
    }
}
