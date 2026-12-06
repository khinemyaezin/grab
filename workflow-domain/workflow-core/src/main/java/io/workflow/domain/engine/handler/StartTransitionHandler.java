package io.workflow.domain.engine.handler;

import io.workflow.domain.core.exception.WorkflowCorrelationException;
import io.workflow.domain.core.status.ExecutionStatus;
import io.workflow.domain.core.status.SignalDisposition;
import io.workflow.domain.definition.model.WorkflowDefinition;
import io.workflow.domain.engine.policy.WorkflowAdvancer;
import io.workflow.domain.engine.state.NodeExecution;
import io.workflow.domain.engine.state.WorkflowExecutionState;
import io.workflow.domain.engine.state.WorkflowTransition;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class StartTransitionHandler {

    private final WorkflowAdvancer advancer;

    public StartTransitionHandler(WorkflowAdvancer advancer) {
        this.advancer = Objects.requireNonNull(advancer, "advancer");
    }

    public <I, O> WorkflowTransition start(
            WorkflowDefinition<I, O> definition,
            String executionId,
            String callerScope,
            int payloadVersion,
            I input,
            Instant now
    ) {
        Objects.requireNonNull(definition, "definition");
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(now, "now");
        if (!definition.inputType().isInstance(input)) {
            throw new IllegalArgumentException("input does not match workflow input type");
        }
        if (definition.identity().payloadVersion() != payloadVersion) {
            throw new WorkflowCorrelationException(
                    "Payload version " + payloadVersion + " does not match definition " + definition.identity()
            );
        }
        Map<String, NodeExecution> nodes = new LinkedHashMap<>();
        for (String nodeId : definition.nodes().keySet()) {
            nodes.put(nodeId, NodeExecution.pending(nodeId));
        }
        WorkflowExecutionState state = new WorkflowExecutionState(
                executionId,
                definition.name(),
                definition.version(),
                callerScope,
                payloadVersion,
                ExecutionStatus.RUNNING,
                input,
                nodes,
                Map.of(),
                Map.of(),
                Map.of(),
                Set.of(),
                null,
                null
        );
        return advancer.advance(definition, state, now, SignalDisposition.ACCEPTED);
    }
}
