package io.workflow.domain.engine.policy;

import io.workflow.domain.core.exception.WorkflowCorrelationException;
import io.workflow.domain.definition.model.WorkflowDefinition;
import io.workflow.domain.definition.node.WorkflowNode;
import io.workflow.domain.engine.compensation.CompensationOrchestrator;
import io.workflow.domain.engine.state.WorkflowExecutionState;

import java.util.Objects;

public final class DefinitionIntegrityVerifier {

    public void verify(WorkflowDefinition<?, ?> definition, WorkflowExecutionState state) {
        Objects.requireNonNull(definition, "definition");
        Objects.requireNonNull(state, "state");
        boolean mismatch = !definition.name().equals(state.workflowName())
                || definition.version() != state.definitionVersion()
                || definition.identity().payloadVersion() != state.payloadVersion();
        if (mismatch) {
            throw new WorkflowCorrelationException("Definition name/version does not match execution state");
        }
        if (!definition.nodes().keySet().containsAll(state.nodes().keySet())) {
            throw new WorkflowCorrelationException("Execution state contains nodes outside the supplied definition");
        }
        boolean foreignCompensation = state.compensationNodes().keySet().stream()
                .map(CompensationOrchestrator::sourceNodeId)
                .anyMatch(id -> !definition.nodes().containsKey(id));
        if (foreignCompensation) {
            throw new WorkflowCorrelationException("Execution state contains compensation nodes outside the supplied definition");
        }
    }

    public WorkflowNode requireNode(WorkflowDefinition<?, ?> definition, String nodeId) {
        WorkflowNode node = definition.nodes().get(nodeId);
        if (node == null) {
            throw new IllegalArgumentException("Unknown workflow node: " + nodeId);
        }
        return node;
    }
}
