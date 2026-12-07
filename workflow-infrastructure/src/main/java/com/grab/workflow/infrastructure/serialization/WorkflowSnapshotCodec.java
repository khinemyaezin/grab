package com.grab.workflow.infrastructure.serialization;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.grab.workflow.infrastructure.entity.WorkflowExecutionEntity;
import com.grab.workflow.infrastructure.entity.WorkflowNodeExecutionEntity;
import io.workflow.domain.core.exception.WorkflowCorrelationException;
import io.workflow.domain.core.identity.WorkflowUnit;
import io.workflow.domain.core.status.ExecutionStatus;
import io.workflow.domain.core.status.NodeExecutionStatus;
import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.definition.model.CompensationDefinition;
import io.workflow.domain.definition.model.WorkflowDefinition;
import io.workflow.domain.definition.node.DelayNode;
import io.workflow.domain.definition.node.MapNode;
import io.workflow.domain.definition.node.ParallelNode;
import io.workflow.domain.definition.node.SequenceNode;
import io.workflow.domain.definition.node.TaskNode;
import io.workflow.domain.definition.node.WaitForSignalNode;
import io.workflow.domain.definition.node.WorkflowNode;
import io.workflow.domain.definition.validation.WorkflowDefinitionValidator;
import io.workflow.domain.engine.state.NodeAttempt;
import io.workflow.domain.engine.state.NodeExecution;
import io.workflow.domain.engine.state.WorkflowExecutionState;

import java.math.BigDecimal;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class WorkflowSnapshotCodec {

    private static final TypeReference<Map<String, Boolean>> BOOLEAN_MAP = new TypeReference<>() {
    };
    private static final TypeReference<Set<String>> STRING_SET = new TypeReference<>() {
    };

    private final JacksonWorkflowPayloadCodec payloadCodec;

    public WorkflowSnapshotCodec(JacksonWorkflowPayloadCodec payloadCodec) {
        this.payloadCodec = Objects.requireNonNull(payloadCodec, "payloadCodec");
    }

    public WorkflowExecutionState restore(
            WorkflowExecutionEntity execution,
            List<WorkflowNodeExecutionEntity> rows,
            WorkflowDefinition<?, ?> definition
    ) {
        boolean metadataMismatch = !definition.name().equals(execution.getDefinitionName())
                || definition.version() != execution.getDefinitionVersion()
                || definition.identity().payloadVersion() != execution.getPayloadVersion();
        if (metadataMismatch) {
            throw new WorkflowCorrelationException("Snapshot does not match the pinned definition");
        }
        String inputJson = execution.getInputJson();
        Class<?> inputType = definition.inputType();
        Object input = payloadCodec.readTyped(inputJson, inputType);
        Map<String, Boolean> choices = readBooleanMap(execution.getChoicesJson());
        Set<String> acceptedSignals = readStringSet(execution.getAcceptedSignalsJson());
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
        restoreNode(definition.root(), forward, nodes);
        Map<String, NodeExecution> compensated = new LinkedHashMap<>();
        for (WorkflowNodeExecutionEntity row : compensation.values()) {
            String id = row.getNodeId();
            if (!id.startsWith(WorkflowDefinitionValidator.COMPENSATION_PREFIX)) {
                throw new IllegalStateException("Invalid compensation snapshot node: " + id);
            }
            String sourceId = id.substring(WorkflowDefinitionValidator.COMPENSATION_PREFIX.length());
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
            verifyValue(row.getInputJson(), resolvedInput);
            WorkflowUnit output = payloadCodec.readTyped(row.getOutputJson(), WorkflowUnit.class);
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
        verifyValue(execution.getResultJson(), result);
        return new WorkflowExecutionState(
                execution.getId(),
                execution.getDefinitionName(),
                execution.getDefinitionVersion(),
                execution.getCallerScope(),
                execution.getPayloadVersion(),
                execution.getStatus(),
                input,
                nodes,
                compensated,
                outputs,
                choices,
                acceptedSignals,
                execution.getFailureReason(),
                result
        );
    }

    private void restoreNode(
            WorkflowNode node,
            Map<String, WorkflowNodeExecutionEntity> rows,
            Map<String, NodeExecution> restored
    ) {
        WorkflowNodeExecutionEntity row = rows.get(node.id());
        Object input = null;
        Object output = null;
        switch (node) {
            case SequenceNode<?> sequence -> {
                for (WorkflowNode child : sequence.children()) {
                    restoreNode(child, rows, restored);
                }
                validateSettledChildren(sequence, row, restored);
            }
            case ParallelNode<?> parallel -> {
                for (WorkflowNode branch : parallel.branches()) {
                    restoreNode(branch, rows, restored);
                }
                validateSettledChildren(parallel, row, restored);
            }
            case MapNode<?, ?> map -> {
                if (row.getStatus() == NodeExecutionStatus.SUCCEEDED) {
                    output = payloadCodec.readTyped(row.getOutputJson(), map.outputType());
                }
            }
            case TaskNode<?, ?, ?, ?> task -> {
                if (row.getInputJson() != null) {
                    input = payloadCodec.readTyped(row.getInputJson(), task.inputType());
                }
                if (row.getStatus() == NodeExecutionStatus.SUCCEEDED) {
                    output = payloadCodec.readTyped(row.getOutputJson(), task.outputType());
                }
            }
            case WaitForSignalNode<?, ?> wait -> {
                if (row.getStatus() == NodeExecutionStatus.SUCCEEDED) {
                    output = payloadCodec.readTyped(row.getOutputJson(), wait.payloadType());
                }
            }
            case DelayNode<?> delay -> {
                if (row.getStatus() == NodeExecutionStatus.SUCCEEDED) {
                    output = payloadCodec.readTyped(row.getOutputJson(), WorkflowUnit.class);
                }
            }
        }
        verifyValue(row.getInputJson(), input);
        verifyValue(row.getOutputJson(), output);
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
                    || childStatus == NodeExecutionStatus.SKIPPED;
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
                generation
        );
        return new NodeExecution(
                row.getNodeId(),
                row.getStatus(),
                row.getPhase(),
                attempt,
                input,
                output,
                row.getErrorMessage()
        );
    }

    private void verifyValue(String json, Object value) {
        String restored = value == null ? null : payloadCodec.writeTyped(value);
        JsonNode expected = payloadCodec.readTyped(json, JsonNode.class);
        JsonNode actual = payloadCodec.readTyped(restored, JsonNode.class);
        if (!jsonEquivalent(expected, actual)) {
            throw new IllegalStateException("Stored workflow value does not match its definition and upstream values");
        }
    }

    private static boolean jsonEquivalent(JsonNode expected, JsonNode actual) {
        if (isNullOrMissing(expected) && isNullOrMissing(actual)) {
            return true;
        }
        if (isNullOrMissing(expected) || isNullOrMissing(actual)) {
            return false;
        }
        if (expected.isNumber() && actual.isNumber()) {
            BigDecimal expectedDecimal = expected.decimalValue();
            BigDecimal actualDecimal = actual.decimalValue();
            return expectedDecimal.compareTo(actualDecimal) == 0;
        }
        if (expected.isObject() && actual.isObject()) {
            Set<String> allFields = new LinkedHashSet<>();
            Iterator<String> expectedNames = expected.fieldNames();
            while (expectedNames.hasNext()) {
                allFields.add(expectedNames.next());
            }
            Iterator<String> actualNames = actual.fieldNames();
            while (actualNames.hasNext()) {
                allFields.add(actualNames.next());
            }
            for (String field : allFields) {
                JsonNode expectedChild = expected.get(field);
                JsonNode actualChild = actual.get(field);
                if (!jsonEquivalent(expectedChild, actualChild)) {
                    return false;
                }
            }
            return true;
        }
        if (expected.isArray() && actual.isArray()) {
            int size = expected.size();
            if (size != actual.size()) {
                return false;
            }
            for (int index = 0; index < size; index++) {
                JsonNode expectedItem = expected.get(index);
                JsonNode actualItem = actual.get(index);
                if (!jsonEquivalent(expectedItem, actualItem)) {
                    return false;
                }
            }
            return true;
        }
        return Objects.equals(expected, actual);
    }

    private static boolean isNullOrMissing(JsonNode node) {
        return node == null || node.isNull() || node.isMissingNode();
    }

    private Map<String, Boolean> readBooleanMap(String value) {
        if (value == null || value.isBlank()) {
            return Map.of();
        }
        try {
            Map<String, Boolean> parsed = payloadCodec.readTyped(value, BOOLEAN_MAP);
            return parsed == null ? Map.of() : parsed;
        } catch (WorkflowPayloadCodecException exception) {
            throw new IllegalStateException("Invalid workflow choices snapshot", exception);
        }
    }

    private Set<String> readStringSet(String value) {
        if (value == null || value.isBlank()) {
            return Set.of();
        }
        try {
            Set<String> parsed = payloadCodec.readTyped(value, STRING_SET);
            return parsed == null ? Set.of() : parsed;
        } catch (WorkflowPayloadCodecException exception) {
            throw new IllegalStateException("Invalid workflow accepted signals snapshot", exception);
        }
    }
}
