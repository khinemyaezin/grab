package com.grab.service.workflow.internal.adapter.inbound.event;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.id.impl.CommonId;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.workflow.infrastructure.event.WorkflowTaskOutcomeEvent;
import com.grab.service.workflow.internal.command.model.AcceptWorkflowSignalCommand;
import com.grab.service.workflow.internal.error.WorkflowServiceException;
import com.grab.service.workflow.internal.model.SignalMessage;
import com.grab.service.workflow.internal.model.SignalOutcome;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public class WorkflowTaskOutcomeEventListener {

    private static final Logger log = Loggers.getLogger(WorkflowTaskOutcomeEventListener.class);

    private final CommandBus commandBus;

    public WorkflowTaskOutcomeEventListener(@Qualifier("workflowCommandBus") CommandBus commandBus) {
        this.commandBus = Objects.requireNonNull(commandBus, "commandBus");
    }

    @EventListener
    public void onTaskOutcome(WorkflowTaskOutcomeEvent event) {
        SignalMessage message = new SignalMessage(
                event.messageId(),
                new CommonId(event.executionId()),
                event.nodeId(),
                event.logicalOperationId(),
                event.attemptId(),
                event.attempt(),
                event.phase(),
                SignalOutcome.valueOf(event.outcome().name()),
                event.payloadJson(),
                event.payloadVersion(),
                event.callerScope(),
                event.failureClassification(),
                event.errorCode(),
                event.errorMessage(),
                event.occurredAt()
        );
        try {
            WorkflowServiceException.translate(() -> commandBus.dispatch(new AcceptWorkflowSignalCommand(message)));
        } catch (RuntimeException exception) {
            log.error("Failed to route task outcome event {} to command bus", event.messageId(), exception);
            throw new IllegalStateException("Failed to accept workflow task outcome: " + exception.getMessage(), exception);
        }
    }
}
