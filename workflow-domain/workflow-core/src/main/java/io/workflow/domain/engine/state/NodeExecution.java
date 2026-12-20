package io.workflow.domain.engine.state;

import io.workflow.domain.core.status.NodeExecutionStatus;
import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.core.validation.WorkflowPreconditions;

import java.time.Instant;
import java.util.Objects;

public record NodeExecution(
        String nodeId,
        NodeExecutionStatus status,
        WorkflowPhase phase,
        NodeAttempt attempt,
        Object input,
        Object output,
        String error
) {

    public NodeExecution {
        nodeId = WorkflowPreconditions.requireNonBlank(nodeId, "nodeId");
        status = Objects.requireNonNull(status, "status");
        phase = Objects.requireNonNull(phase, "phase");
        attempt = Objects.requireNonNull(attempt, "attempt");
        if (status == NodeExecutionStatus.DISPATCHED) {
            WorkflowPreconditions.requireNonBlank(attempt.logicalOperationId(), "logicalOperationId");
            WorkflowPreconditions.requireNonBlank(attempt.id(), "attemptId");
            Objects.requireNonNull(attempt.deadline(), "deadline");
            WorkflowPreconditions.requirePositive(attempt.number(), "attempt");
        }
    }

    public static NodeExecution pending(String nodeId) {
        return new NodeExecution(
                nodeId,
                NodeExecutionStatus.PENDING,
                WorkflowPhase.FORWARD,
                NodeAttempt.initial(),
                null,
                null,
                null
        );
    }

    public static NodeExecution pendingCompensation(String nodeId, Object input) {
        Objects.requireNonNull(input, "input");
        return new NodeExecution(
                nodeId,
                NodeExecutionStatus.ACTIVE,
                WorkflowPhase.COMPENSATION,
                NodeAttempt.initial(),
                input,
                null,
                null
        );
    }

    public NodeExecution active(Object resolvedInput) {
        return new NodeExecution(
                nodeId,
                NodeExecutionStatus.ACTIVE,
                phase,
                attempt,
                resolvedInput,
                output,
                error
        );
    }

    public NodeExecution dispatch(String operationId, String nextAttemptId, Object resolvedInput, Instant nextDeadline) {
        NodeAttempt next = attempt.dispatch(operationId, nextAttemptId, nextDeadline);
        return new NodeExecution(
                nodeId,
                NodeExecutionStatus.DISPATCHED,
                phase,
                next,
                resolvedInput,
                output,
                null
        );
    }

    public NodeExecution succeed(Object result) {
        NodeExecutionStatus completed = phase == WorkflowPhase.COMPENSATION
                ? NodeExecutionStatus.COMPENSATED
                : NodeExecutionStatus.SUCCEEDED;
        return transition(completed, result, null);
    }

    public NodeExecution retryWait(Instant dueAt, String failure) {
        NodeAttempt next = attempt.scheduleRetry(dueAt);
        return new NodeExecution(
                nodeId,
                NodeExecutionStatus.RETRY_WAIT,
                phase,
                next,
                input,
                output,
                failure
        );
    }

    public NodeExecution retryPending() {
        return transition(NodeExecutionStatus.PENDING, output, error);
    }

    public NodeExecution fail(String failure) {
        return transition(NodeExecutionStatus.FAILED, output, failure);
    }

    public NodeExecution unknown(String failure) {
        return transition(NodeExecutionStatus.UNKNOWN, output, failure);
    }

    public NodeExecution skipped() {
        return transition(NodeExecutionStatus.SKIPPED, output, null);
    }

    public String logicalOperationId() {
        return attempt.logicalOperationId();
    }

    public String attemptId() {
        return attempt.id();
    }

    public int attempts() {
        return attempt.number();
    }

    public Instant deadline() {
        return attempt.deadline();
    }

    public Instant retryAt() {
        return attempt.retryAt();
    }

    public int generation() {
        return attempt.generation();
    }

    private NodeExecution transition(NodeExecutionStatus nextStatus, Object result, String failure) {
        NodeAttempt next = attempt.clearRetry();
        return new NodeExecution(nodeId, nextStatus, phase, next, input, result, failure);
    }
}
