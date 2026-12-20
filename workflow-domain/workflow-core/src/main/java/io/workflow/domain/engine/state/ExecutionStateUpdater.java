package io.workflow.domain.engine.state;

import io.workflow.domain.core.status.ExecutionStatus;

import java.util.Map;
import java.util.Set;

public final class ExecutionStateUpdater {

    private final WorkflowExecutionState original;
    private ExecutionStatus status;
    private Map<String, NodeExecution> nodes;
    private Map<String, NodeExecution> compensationNodes;
    private Map<String, Object> outputs;
    private Map<String, Boolean> choices;
    private Set<String> acceptedSignals;
    private String failureReason;
    private Object result;

    private ExecutionStateUpdater(WorkflowExecutionState original) {
        this.original = original;
        this.status = original.status();
        this.nodes = original.nodes();
        this.compensationNodes = original.compensationNodes();
        this.outputs = original.outputs();
        this.choices = original.choices();
        this.acceptedSignals = original.acceptedSignals();
        this.failureReason = original.failureReason();
        this.result = original.result();
    }

    public static ExecutionStateUpdater from(WorkflowExecutionState state) {
        return new ExecutionStateUpdater(state);
    }

    public ExecutionStateUpdater status(ExecutionStatus status) {
        this.status = status;
        return this;
    }

    public ExecutionStateUpdater nodes(Map<String, NodeExecution> nodes) {
        this.nodes = nodes;
        return this;
    }

    public ExecutionStateUpdater compensationNodes(Map<String, NodeExecution> compensationNodes) {
        this.compensationNodes = compensationNodes;
        return this;
    }

    public ExecutionStateUpdater outputs(Map<String, Object> outputs) {
        this.outputs = outputs;
        return this;
    }

    public ExecutionStateUpdater choices(Map<String, Boolean> choices) {
        this.choices = choices;
        return this;
    }

    public ExecutionStateUpdater acceptedSignals(Set<String> acceptedSignals) {
        this.acceptedSignals = acceptedSignals;
        return this;
    }

    public ExecutionStateUpdater failureReason(String failureReason) {
        this.failureReason = failureReason;
        return this;
    }

    public ExecutionStateUpdater result(Object result) {
        this.result = result;
        return this;
    }

    public WorkflowExecutionState build() {
        return new WorkflowExecutionState(
                original.executionId(),
                original.workflowName(),
                original.definitionVersion(),
                original.callerScope(),
                original.payloadVersion(),
                status,
                original.input(),
                nodes,
                compensationNodes,
                outputs,
                choices,
                acceptedSignals,
                failureReason,
                result
        );
    }
}
