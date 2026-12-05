package com.grab.service.workflow.internal.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.id.impl.CommonId;
import com.grab.framework.workflow.WorkflowDefinition;
import com.grab.framework.workflow.WorkflowDefinitionRegistry;
import com.grab.framework.workflow.WorkflowExecutionState;
import com.grab.framework.workflow.WorkflowPayloadCodec;
import com.grab.framework.workflow.WorkflowRuntime;
import com.grab.framework.workflow.WorkflowStoredExecution;
import com.grab.service.workflow.internal.model.StartMessage;
import com.grab.service.workflow.internal.model.StartResult;
import com.grab.service.workflow.internal.port.inbound.StartWorkflowUseCase;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

@Service
public class StartWorkflowService implements StartWorkflowUseCase {

    private final WorkflowRuntime runtime;
    private final WorkflowDefinitionRegistry definitions;
    private final WorkflowPayloadCodec payloadCodec;
    private final IdGenerator idGenerator;
    private final Clock clock;
    private final boolean startsEnabled;

    public StartWorkflowService(
            WorkflowRuntime runtime,
            WorkflowDefinitionRegistry definitions,
            WorkflowPayloadCodec payloadCodec,
            IdGenerator idGenerator,
            @Qualifier("workflowClock") Clock clock,
            @Value("${workflow.starts-enabled:true}") boolean startsEnabled
    ) {
        this.runtime = Objects.requireNonNull(runtime, "runtime");
        this.definitions = Objects.requireNonNull(definitions, "definitions");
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
        WorkflowDefinition<?, ?> definition = definitions.require(definitionName, definitionVersion);
        int payloadVersion = message.payloadVersion();
        WorkflowPayloadCodec codec = payloadCodec.require(definition, payloadVersion);
        Object input = codec.readTyped(message.inputJson(), definition.inputType());
        String callerScope = message.callerScope();
        definitions.validateStart(definition, callerScope, input);
        Id generatedId = idGenerator.generateId();
        String executionId = generatedId.getValue();
        Instant now = clock.instant();
        WorkflowRuntime.RuntimeStartResult result = runtime.start(
                definitionName,
                definitionVersion,
                payloadVersion,
                callerScope,
                message.idempotencyKey(),
                input,
                executionId,
                now
        );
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
