package com.grab.service.workflow.internal.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.id.impl.CommonId;
import com.grab.service.workflow.internal.model.StartMessage;
import com.grab.service.workflow.internal.model.StartResult;
import com.grab.service.workflow.internal.port.inbound.StartWorkflowUseCase;
import com.grab.workflow.infrastructure.serialization.JacksonWorkflowPayloadCodec;
import io.workflow.domain.definition.model.WorkflowDefinition;
import io.workflow.domain.engine.state.WorkflowExecutionState;
import io.workflow.domain.runtime.port.RuntimeStartResult;
import io.workflow.domain.runtime.port.StartWorkflowCommand;
import io.workflow.domain.runtime.port.WorkflowExecutionStarter;
import io.workflow.domain.runtime.registry.WorkflowDefinitionCatalog;
import io.workflow.domain.runtime.spi.persistence.WorkflowStoredExecution;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

@Service
public class StartWorkflowService implements StartWorkflowUseCase {

    private final WorkflowExecutionStarter starter;
    private final WorkflowDefinitionCatalog definitionCatalog;
    private final JacksonWorkflowPayloadCodec payloadCodec;
    private final IdGenerator idGenerator;
    private final Clock clock;
    private final boolean startsEnabled;

    public StartWorkflowService(
            WorkflowExecutionStarter starter,
            WorkflowDefinitionCatalog definitionCatalog,
            JacksonWorkflowPayloadCodec payloadCodec,
            IdGenerator idGenerator,
            @Qualifier("workflowClock") Clock clock,
            @Value("${workflow.starts-enabled:true}") boolean startsEnabled
    ) {
        this.starter = Objects.requireNonNull(starter, "starter");
        this.definitionCatalog = Objects.requireNonNull(definitionCatalog, "definitionCatalog");
        this.payloadCodec = Objects.requireNonNull(payloadCodec, "payloadCodec");
        this.idGenerator = Objects.requireNonNull(idGenerator, "idGenerator");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.startsEnabled = startsEnabled;
    }

    @Override
    public StartResult execute(StartMessage message) {
        if (!startsEnabled) {
            throw new IllegalStateException("Workflow starts are disabled");
        }
        String definitionName = message.definitionName();
        int definitionVersion = message.definitionVersion();
        WorkflowDefinition<?, ?> definition = definitionCatalog.require(definitionName, definitionVersion);
        int payloadVersion = message.payloadVersion();
        Object input = payloadCodec.readTyped(message.inputJson(), definition.inputType());
        Id generatedId = idGenerator.generateId();
        String executionId = generatedId.getValue();
        Instant now = clock.instant();
        StartWorkflowCommand command = new StartWorkflowCommand(
                definitionName,
                definitionVersion,
                payloadVersion,
                message.callerScope(),
                message.idempotencyKey(),
                input,
                executionId
        );
        RuntimeStartResult result = starter.start(command, now);
        WorkflowStoredExecution execution = result.execution();
        WorkflowExecutionState state = execution.state();
        return new StartResult(
                new CommonId(state.executionId()),
                state.workflowName(),
                state.definitionVersion(),
                state.status().name(),
                execution.createdAt()
        );
    }
}
