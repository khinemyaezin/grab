package io.workflow.domain.definition.model;

import io.workflow.domain.core.exception.WorkflowMappingException;
import io.workflow.domain.core.status.NodeExecutionStatus;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class StepContext<I> {

    private final I input;
    private final Map<String, Object> outputs;
    private final Map<String, NodeExecutionStatus> statuses;

    public StepContext(I input, Map<String, Object> outputs) {
        this(input, outputs, Map.of());
    }

    public StepContext(I input, Map<String, Object> outputs, Map<String, NodeExecutionStatus> statuses) {
        this.input = Objects.requireNonNull(input, "input");
        this.outputs = Objects.requireNonNull(outputs, "outputs");
        this.statuses = Objects.requireNonNull(statuses, "statuses");
    }

    public I input() {
        return input;
    }

    public <T> T get(StepRef<T> ref) {
        Objects.requireNonNull(ref, "ref");
        String nodeId = ref.nodeId();
        Object value = outputs.get(nodeId);
        if (value == null) {
            throw new WorkflowMappingException("Required step output is unavailable: " + nodeId);
        }
        Class<T> outputType = ref.outputType();
        if (!outputType.isInstance(value)) {
            throw new WorkflowMappingException("Step output for " + nodeId + " does not match " + outputType.getName());
        }
        return outputType.cast(value);
    }

    public <T> Optional<T> find(StepRef<T> ref) {
        Objects.requireNonNull(ref, "ref");
        String nodeId = ref.nodeId();
        Object value = outputs.get(nodeId);
        if (value == null) {
            return Optional.empty();
        }
        Class<T> outputType = ref.outputType();
        if (!outputType.isInstance(value)) {
            throw new WorkflowMappingException("Step output for " + nodeId + " does not match " + outputType.getName());
        }
        return Optional.of(outputType.cast(value));
    }

    public boolean completed(StepRef<?> ref) {
        Objects.requireNonNull(ref, "ref");
        String nodeId = ref.nodeId();
        if (outputs.containsKey(nodeId)) {
            return true;
        }
        NodeExecutionStatus status = statuses.get(nodeId);
        return status == NodeExecutionStatus.SUCCEEDED;
    }

    public boolean failed(StepRef<?> ref) {
        Objects.requireNonNull(ref, "ref");
        String nodeId = ref.nodeId();
        NodeExecutionStatus status = statuses.get(nodeId);
        return status == NodeExecutionStatus.FAILED;
    }
}
