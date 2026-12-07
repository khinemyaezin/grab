package io.workflow.domain.engine.policy;

import io.workflow.domain.core.retry.RetryPolicy;
import io.workflow.domain.core.status.TimerPurpose;
import io.workflow.domain.core.status.WorkflowFailureClassification;
import io.workflow.domain.engine.message.WorkflowSignal;
import io.workflow.domain.engine.message.WorkflowTimerIntent;
import io.workflow.domain.engine.state.NodeExecution;

import java.time.Duration;
import java.time.Instant;

public final class RetryScheduler {

    public Decision afterFailure(
            NodeExecution node,
            RetryPolicy policy,
            WorkflowSignal signal,
            Instant processingTime
    ) {
        if (signal.failureClassification() != WorkflowFailureClassification.RETRYABLE
                || node.attempts() >= policy.maxAttempts()) {
            NodeExecution failed = node.fail(signal.error());
            return new Decision(failed, null);
        }
        Duration delay = policy.delayForAttempt(node.attempts());
        Instant dueAt = processingTime.plus(delay);
        NodeExecution state = node.retryWait(dueAt, signal.error());
        WorkflowTimerIntent timer = new WorkflowTimerIntent(
                node.nodeId(),
                node.logicalOperationId(),
                TimerPurpose.RETRY,
                state.generation(),
                dueAt,
                node.phase()
        );
        return new Decision(state, timer);
    }

    public record Decision(NodeExecution state, WorkflowTimerIntent timer) {
    }
}
