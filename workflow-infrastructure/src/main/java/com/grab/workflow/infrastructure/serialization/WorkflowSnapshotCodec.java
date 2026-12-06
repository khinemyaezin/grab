package com.grab.workflow.infrastructure.serialization;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.grab.framework.workflow.CompensationDefinition;
import com.grab.framework.workflow.DelayNode;
import com.grab.framework.workflow.ExecutionStatus;
import com.grab.framework.workflow.MapNode;
import com.grab.framework.workflow.NodeAttempt;
import com.grab.framework.workflow.NodeExecution;
import com.grab.framework.workflow.NodeExecutionStatus;
import com.grab.framework.workflow.ParallelNode;
import com.grab.framework.workflow.SequenceNode;
import com.grab.framework.workflow.TaskFailurePolicy;
import com.grab.framework.workflow.TaskNode;
import com.grab.framework.workflow.WaitForSignalNode;
import com.grab.framework.workflow.WorkflowCorrelationException;
import com.grab.framework.workflow.WorkflowDefinition;
import com.grab.framework.workflow.WorkflowExecutionState;
import com.grab.framework.workflow.WorkflowNode;
import com.grab.framework.workflow.WorkflowPayloadCodec;
import com.grab.framework.workflow.WorkflowPhase;
import com.grab.framework.workflow.WorkflowUnit;
import com.grab.workflow.infrastructure.entity.WorkflowExecutionEntity;
import com.grab.workflow.infrastructure.entity.WorkflowNodeExecutionEntity;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class WorkflowSnapshotCodec {

    private static final JsonMapper JSON = new JsonMapper();
    private static final TypeReference<Map<String, String>> STRING_MAP = new TypeReference<>() {
    };
    private final WorkflowPayloadCodec codecs;

    public WorkflowSnapshotCodec(WorkflowPayloadCodec codecs) {
        this.codecs = Objects.requireNonNull(codecs, "codecs");
    }

    public WorkflowExecutionState restore(
            WorkflowExecutionEntity execution,
            List<WorkflowNodeExecutionEntity> rows,
            WorkflowDefinition<?, ?> definition
    ) {
        boolean metadataMismatch = !definition.name().equals(execution.getDefinitionName())
                || definition.version() != execution.getDefinitionVersion()
                || !definition.fingerprint().equals(execution.getDefinitionFingerprint());
        if (metadataMismatch) {
            throw new WorkflowCorrelationException("Snapshot does not match the pinned definition");
        }
        WorkflowPayloadCodec codec = codecs.require(definition, execution.getPayloadVersion());
        Object input = codec.readTyped(execution.getInputJson(), definition.inputType());
        Map<String, String> choices = readMap(execution.getChoicesJson());
        Map<String, String> acceptedSignals = readMap(execution.getAcceptedSignalsJson());
        Map<String, WorkflowNodeExecutionEntity> forward = new LinkedHashMap<>();
        Map<String, WorkflowNodeExecutionEntity> compensation = new LinkedHashMap<>();
        for (WorkflowNodeExecutionEntity row : rows) {
            Map<String, WorkflowNodeExecutionEntity> target = row.getPhase() == WorkflowPhase.FORWARD
                    ? forward
                    : compensation;
            target.put(row.getNodeId(), row);
        }
        if (!forward.keySet().equals(definition.nodes().keySet())) {
            throw new IllegalStateException("Snapshot nodes do not match the pinned definition");
        }
        Map<String, NodeExecution> nodes = new LinkedHashMap<>();
        restoreNode(definition.root(), forward, nodes, codec);
        Map<String, NodeExecution> compensated = new LinkedHashMap<>();
        for (WorkflowNodeExecutionEntity row : compensation.values()) {
            String id = row.getNodeId();
            if (!id.startsWith("comp:")) {
                throw new IllegalStateException("Invalid compensation snapshot node: " + id);
            }
            String sourceId = id.substring("comp:".length());
            NodeExecution source = nodes.get(sourceId);
            WorkflowNode sourceDefinition = definition.nodes().get(sourceId);
            boolean invalidSource = !(sourceDefinition instanceof TaskNode<?, ?, ?, ?> task)
                    || task.compensation().isEmpty()
                    || source == null
                    || source.status() != NodeExecutionStatus.SUCCEEDED;
            if (invalidSource) {
                throw new IllegalStateException("Invalid compensation source: " + sourceId);
            }
            TaskNode<?, ?, ?, ?> task = (TaskNode<?, ?, ?, ?>) sourceDefinition;
            CompensationDefinition<?, ?, ?> compDef = task.compensation().orElseThrow();
            Object resolvedInput = compDef.buildInput(source.input(), source.output());
            verifyValue(row.getInputJson(), resolvedInput, codec);
            WorkflowUnit output = codec.readTyped(row.getOutputJson(), WorkflowUnit.class);
            compensated.put(id, toNode(row, resolvedInput, output));
        }
        Map<String, Object> outputs = new LinkedHashMap<>();
        for (NodeExecution node : nodes.values()) {
            if (node.output() != null) {
                outputs.put(node.nodeId(), node.output());
            }
        }
        Object result = execution.getStatus() == ExecutionStatus.COMPLETED
                ? outputs.get(definition.outputNodeId())
                : null;
        verifyValue(execution.getResultJson(), result, codec);
        return new WorkflowExecutionState(
                execution.getId(),
                execution.getDefinitionName(),
                execution.getDefinitionVersion(),
                execution.getDefinitionFingerprint(),
                execution.getCallerScope(),
                execution.getPayloadVersion(),
                execution.getStatus(),
                input,
                nodes,
                compensated,
                outputs,
                choices,
                acceptedSignals,
                execution.isCancellationRequested(),
                execution.getFailureReason(),
                result
        );
    }

    private void restoreNode(
            WorkflowNode node,
            Map<String, WorkflowNodeExecutionEntity> rows,
            Map<String, NodeExecution> restored,
            WorkflowPayloadCodec codec
    ) {
        WorkflowNodeExecutionEntity row = rows.get(node.id());
        Object input = null;
        Object output = null;
        switch (node) {
            case SequenceNode<?> sequence -> {
                for (WorkflowNode child : sequence.children()) {
                    restoreNode(child, rows, restored, codec);
                }
                validateSettledChildren(sequence, row, restored);
            }
            case ParallelNode<?> parallel -> {
                for (WorkflowNode branch : parallel.branches()) {
                    restoreNode(branch, rows, restored, codec);
                }
                validateSettledChildren(parallel, row, restored);
            }
            case MapNode<?, ?> map -> {
                if (row.getStatus() == NodeExecutionStatus.SUCCEEDED) {
                    output = codec.readTyped(row.getOutputJson(), map.outputType());
                }
            }
            case TaskNode<?, ?, ?, ?> task -> {
                if (row.getInputJson() != null) {
                    input = codec.readTyped(row.getInputJson(), task.inputType());
                }
                if (row.getStatus() == NodeExecutionStatus.SUCCEEDED) {
                    output = codec.readTyped(row.getOutputJson(), task.outputType());
                }
            }
            case WaitForSignalNode<?, ?> wait -> {
                if (row.getStatus() == NodeExecutionStatus.SUCCEEDED) {
                    output = codec.readTyped(row.getOutputJson(), wait.payloadType());
                }
            }
            case DelayNode<?> delay -> {
                if (row.getStatus() == NodeExecutionStatus.SUCCEEDED) {
                    output = codec.readTyped(row.getOutputJson(), WorkflowUnit.class);
                }
            }
        }
        verifyValue(row.getInputJson(), input, codec);
        verifyValue(row.getOutputJson(), output, codec);
        restored.put(node.id(), toNode(row, input, output));
    }

    private static void validateSettledChildren(
            WorkflowNode node,
            WorkflowNodeExecutionEntity row,
            Map<String, NodeExecution> restored
    ) {
        if (row.getStatus() != NodeExecutionStatus.SUCCEEDED) {
            return;
        }
        for (WorkflowNode child : node.children()) {
            NodeExecution execution = restored.get(child.id());
            NodeExecutionStatus childStatus = execution.status();
            boolean ok = childStatus == NodeExecutionStatus.SUCCEEDED
                    || childStatus == NodeExecutionStatus.SKIPPED
                    || (childStatus == NodeExecutionStatus.FAILED
                    && child instanceof TaskNode<?, ?, ?, ?> task
                    && task.failurePolicy() == TaskFailurePolicy.CONTINUE);
            if (!ok) {
                throw new IllegalStateException("Completed workflow node has an incomplete child: " + child.id());
            }
        }
    }

    private NodeExecution toNode(WorkflowNodeExecutionEntity row, Object input, Object output) {
        int generation = Math.toIntExact(row.getNodeGeneration());
        NodeAttempt attempt = new NodeAttempt(
                row.getLogicalOperationId(),
                row.getAttemptId(),
                row.getAttempts(),
                row.getDeadlineAt(),
                row.getRetryAt(),
                generation,
                row.getReconcileAttempts()
        );
        return new NodeExecution(
                row.getNodeId(),
                row.getStatus(),
                row.getPhase(),
                attempt,
                input,
                output,
                row.getErrorMessage(),
                row.getAcceptedOutcomeJson()
        );
    }

    private void verifyValue(String json, Object value, WorkflowPayloadCodec codec) {
        String restored = value == null ? null : codec.writeTyped(value);
        JsonNode expected = codec.readTyped(json, JsonNode.class);
        JsonNode actual = codec.readTyped(restored, JsonNode.class);
        if (!Objects.equals(expected, actual)) {
            throw new IllegalStateException("Stored workflow value does not match its definition and upstream values");
        }
    }

    private Map<String, String> readMap(String value) {
        if (value == null) {
            return Map.of();
        }
        try {
            return JSON.readValue(value, STRING_MAP);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Invalid workflow snapshot map", exception);
        }
    }
}
