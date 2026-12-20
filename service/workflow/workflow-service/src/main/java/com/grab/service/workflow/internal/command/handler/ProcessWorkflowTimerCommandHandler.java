package com.grab.service.workflow.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.workflow.internal.command.model.ProcessWorkflowTimerCommand;
import com.grab.service.workflow.internal.config.WorkflowConcurrencyRetryable;
import com.grab.service.workflow.internal.config.WorkflowTransactional;
import com.grab.service.workflow.internal.port.inbound.WorkflowTimerProcessingPort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;

@Component
public class ProcessWorkflowTimerCommandHandler implements CommandHandler<ProcessWorkflowTimerCommand, Void> {

    private final WorkflowTimerProcessingPort service;

    public ProcessWorkflowTimerCommandHandler(WorkflowTimerProcessingPort service) {
        this.service = service;
    }

    @Override
    @WorkflowConcurrencyRetryable
    @WorkflowTransactional(propagation = Propagation.REQUIRES_NEW)
    public Void handle(ProcessWorkflowTimerCommand command) {
        service.process(command.claim());
        return null;
    }

    @Override
    public Class<ProcessWorkflowTimerCommand> getCommandType() {
        return ProcessWorkflowTimerCommand.class;
    }
}
