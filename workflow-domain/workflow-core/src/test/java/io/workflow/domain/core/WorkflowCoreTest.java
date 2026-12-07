package io.workflow.domain.core;

import io.workflow.domain.core.exception.WorkflowAuthorizationException;
import io.workflow.domain.core.exception.WorkflowException;
import io.workflow.domain.core.identity.Workflow;
import io.workflow.domain.core.retry.RetryPolicy;
import io.workflow.domain.core.status.ExecutionStatus;
import io.workflow.domain.core.status.NodeExecutionStatus;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorkflowCoreTest {

    @Test
    void computesExponentialAndFixedBackoffDelays() {
        RetryPolicy exponential = RetryPolicy.exponential(4, Duration.ofSeconds(1), 2.0, Duration.ofSeconds(5));
        assertEquals(Duration.ofSeconds(1), exponential.delayForAttempt(1));
        assertEquals(Duration.ofSeconds(2), exponential.delayForAttempt(2));
        assertEquals(Duration.ofSeconds(4), exponential.delayForAttempt(3));
        assertEquals(Duration.ofSeconds(5), exponential.delayForAttempt(4));

        RetryPolicy fixed = RetryPolicy.fixed(3, Duration.ofSeconds(3));
        assertEquals(Duration.ofSeconds(3), fixed.delayForAttempt(1));
        assertEquals(Duration.ofSeconds(3), fixed.delayForAttempt(3));

        RetryPolicy none = RetryPolicy.noRetry();
        assertEquals(1, none.maxAttempts());
    }

    @Test
    void validatesIdentityAndStatusPredicates() {
        Workflow identity = new Workflow("order-fulfillment", 2, 1);
        assertEquals("order-fulfillment", identity.definitionKey().name());
        assertEquals(2, identity.definitionKey().version());

        assertThrows(IllegalArgumentException.class, () -> new Workflow(" ", 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new Workflow("order", 0, 1));

        assertTrue(ExecutionStatus.COMPLETED.isTerminal());
        assertTrue(ExecutionStatus.NEEDS_ATTENTION.isTerminal());
        assertTrue(ExecutionStatus.COMPENSATED.isTerminal());
        assertFalse(ExecutionStatus.RUNNING.isTerminal());

        assertTrue(NodeExecutionStatus.SUCCEEDED.isTerminal());
        assertFalse(NodeExecutionStatus.DISPATCHED.isTerminal());
    }

    @Test
    void sealedExceptionHierarchySupportsPolymorphicHandling() {
        WorkflowAuthorizationException authError = new WorkflowAuthorizationException("scope mismatch");
        assertInstanceOf(WorkflowException.class, authError);
    }
}
