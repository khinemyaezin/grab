package io.workflow.domain.engine;

import io.workflow.domain.core.identity.Workflow;
import io.workflow.domain.core.identity.WorkflowUnit;
import io.workflow.domain.core.retry.RetryPolicy;
import io.workflow.domain.core.status.ExecutionStatus;
import io.workflow.domain.core.status.NodeExecutionStatus;
import io.workflow.domain.core.status.SignalDisposition;
import io.workflow.domain.core.status.TimerPurpose;
import io.workflow.domain.core.status.WorkflowFailureClassification;
import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.core.status.WorkflowSignalOutcome;
import io.workflow.domain.definition.dsl.ParallelScope;
import io.workflow.domain.definition.dsl.WorkflowBuilder;
import io.workflow.domain.definition.model.StepRef;
import io.workflow.domain.definition.model.WorkflowDefinition;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.engine.api.WorkflowTransitionEngine;
import io.workflow.domain.engine.api.WorkflowTransitionEngineFactory;
import io.workflow.domain.engine.message.WorkflowDispatch;
import io.workflow.domain.engine.message.WorkflowSignal;
import io.workflow.domain.engine.message.WorkflowTimer;
import io.workflow.domain.engine.message.WorkflowTimerIntent;
import io.workflow.domain.engine.state.WorkflowTransition;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorkflowTransitionEngineTest {

    private static final Instant START = Instant.parse("2026-01-01T00:00:00Z");

    private static final WorkflowStepDescriptor<String, String, String> CREATE_A =
            WorkflowStepDescriptor.compensable("a.create", String.class, String.class,
                    "a.delete", String.class, (req, res) -> "undo-" + res);

    private static final WorkflowStepDescriptor<String, String, String> CREATE_B =
            WorkflowStepDescriptor.compensable("b.create", String.class, String.class,
                    "b.delete", String.class, (req, res) -> "undo-" + res);

    private static final WorkflowStepDescriptor<String, String, String> CREATE_C =
            WorkflowStepDescriptor.compensable("c.create", String.class, String.class,
                    "c.delete", String.class, (req, res) -> "undo-" + res);

    @Test
    void runsParallelCompensationWavesInReverseCausalOrder() {
        WorkflowBuilder<String> builder = WorkflowBuilder.create(new Workflow("saga", 1, 1), String.class);
        StepRef<String> aRef = builder.step("a", CREATE_A).input(ctx -> ctx.input());
        ParallelScope<String> wave = builder.parallel("fanout");
        StepRef<String> bRef = wave.step("b", CREATE_B).input(ctx -> ctx.get(aRef));
        StepRef<String> cRef = wave.step("c", CREATE_C).input(ctx -> ctx.get(aRef));
        StepRef<String> finalRef = builder.step("final", CREATE_A).input(ctx -> ctx.get(bRef) + ctx.get(cRef));
        WorkflowDefinition<String, String> def = builder.returns(String.class, ctx -> ctx.get(finalRef));

        WorkflowTransitionEngine engine = WorkflowTransitionEngineFactory.create();
        WorkflowTransition t1 = engine.start(def, "exec-1", "tenant-1", 1, "seed", START);
        WorkflowDispatch dA = t1.dispatches().get(0);

        WorkflowTransition t2 = engine.accept(def, t1.state(), succeeded("m1", "exec-1", dA, "A1"), START.plusSeconds(1));
        assertEquals(2, t2.dispatches().size());

        WorkflowTransition t3 = engine.accept(def, t2.state(), succeeded("m2", "exec-1", t2.dispatches().get(0), "B1"), START.plusSeconds(2));
        WorkflowTransition t4 = engine.accept(def, t3.state(), succeeded("m3", "exec-1", t2.dispatches().get(1), "C1"), START.plusSeconds(3));
        assertEquals(1, t4.dispatches().size());
        WorkflowDispatch dFinal = t4.dispatches().get(0);

        WorkflowTransition t5 = engine.accept(def, t4.state(), failed("m4", "exec-1", dFinal, WorkflowFailureClassification.NON_RETRYABLE, "boom"), START.plusSeconds(4));
        assertEquals(ExecutionStatus.COMPENSATING, t5.state().status());
        assertEquals(2, t5.dispatches().size());
        assertTrue(t5.dispatches().stream().allMatch(d -> d.phase() == WorkflowPhase.COMPENSATION));

        WorkflowTransition t6 = engine.accept(def, t5.state(), succeeded("m5", "exec-1", t5.dispatches().get(0), WorkflowUnit.INSTANCE), START.plusSeconds(5));
        WorkflowTransition t7 = engine.accept(def, t6.state(), succeeded("m6", "exec-1", t5.dispatches().get(1), WorkflowUnit.INSTANCE), START.plusSeconds(6));
        assertEquals(1, t7.dispatches().size());
        assertEquals("comp:a", t7.dispatches().get(0).nodeId());
        assertEquals("undo-A1", t7.dispatches().get(0).input());

        WorkflowTransition t8 = engine.accept(def, t7.state(), succeeded("m7", "exec-1", t7.dispatches().get(0), WorkflowUnit.INSTANCE), START.plusSeconds(7));
        assertEquals(ExecutionStatus.COMPENSATED, t8.state().status());
    }

    @Test
    void escalatesToNeedsAttentionWhenTaskDeadlineElapses() {
        WorkflowBuilder<String> builder = WorkflowBuilder.create(new Workflow("deadline", 1, 1), String.class);
        StepRef<String> stepRef = builder.step("work", CREATE_A)
                .timeout(Duration.ofSeconds(10))
                .input(ctx -> ctx.input());
        WorkflowDefinition<String, String> def = builder.returns(String.class, ctx -> ctx.get(stepRef));

        WorkflowTransitionEngine engine = WorkflowTransitionEngineFactory.create();
        WorkflowTransition started = engine.start(def, "exec-3", "tenant-1", 1, "payload", START);
        WorkflowTimerIntent deadline = started.timers().get(0);

        WorkflowTransition attention = engine.onTimer(def, started.state(), toTimer(deadline), START.plusSeconds(11));
        assertEquals(ExecutionStatus.NEEDS_ATTENTION, attention.state().status());
        assertEquals(NodeExecutionStatus.UNKNOWN, attention.state().node("work").status());
        assertTrue(attention.dispatches().isEmpty());
    }

    @Test
    void executesDelayAndWaitForSignalAndPreservesRequestAcrossRetries() {
        AtomicInteger mapperCalls = new AtomicInteger();
        WorkflowBuilder<String> builder = WorkflowBuilder.create(new Workflow("wait-retry", 1, 1), String.class);
        StepRef<String> workRef = builder.step("work", CREATE_A)
                .retry(RetryPolicy.fixed(2, Duration.ofSeconds(2)))
                .input(ctx -> ctx.input() + "#" + mapperCalls.incrementAndGet());
        builder.delay("pause", Duration.ofSeconds(5));
        StepRef<String> waitRef = builder.waitFor("approve", "approved", String.class, Duration.ofSeconds(30));
        WorkflowDefinition<String, String> def = builder.returns(String.class, ctx -> ctx.get(workRef) + "|" + ctx.get(waitRef));

        WorkflowTransitionEngine engine = WorkflowTransitionEngineFactory.create();
        WorkflowTransition t1 = engine.start(def, "exec-4", "tenant-1", 1, "in", START);
        assertEquals("in#1", t1.dispatches().get(0).input());

        WorkflowTransition retryWait = engine.accept(
                def, t1.state(),
                failed("f1", "exec-4", t1.dispatches().get(0), WorkflowFailureClassification.RETRYABLE, "transient"),
                START.plusSeconds(1)
        );
        assertEquals(ExecutionStatus.WAITING, retryWait.state().status());
        WorkflowTimerIntent retryTimer = retryWait.timers().stream()
                .filter(t -> t.purpose() == TimerPurpose.RETRY)
                .findFirst()
                .orElseThrow();

        WorkflowTransition retried = engine.onTimer(def, retryWait.state(), toTimer(retryTimer), START.plusSeconds(4));
        assertEquals(1, mapperCalls.get());
        assertEquals("in#1", retried.dispatches().get(0).input());

        WorkflowTransition afterWork = engine.accept(def, retried.state(), succeeded("s1", "exec-4", retried.dispatches().get(0), "W1"), START.plusSeconds(5));
        WorkflowTimerIntent delayTimer = afterWork.timers().get(0);
        assertEquals(TimerPurpose.DELAY, delayTimer.purpose());

        WorkflowTransition afterDelay = engine.onTimer(def, afterWork.state(), toTimer(delayTimer), START.plusSeconds(11));
        assertEquals(NodeExecutionStatus.DISPATCHED, afterDelay.state().node("approve").status());

        WorkflowSignal approveSignal = new WorkflowSignal(
                "sig-approve", "exec-4", "approve",
                afterDelay.state().node("approve").logicalOperationId(),
                afterDelay.state().node("approve").attemptId(),
                1, WorkflowPhase.FORWARD, WorkflowSignalOutcome.SUCCEEDED,
                "YES", WorkflowFailureClassification.UNCLASSIFIED, null, null, 1, START.plusSeconds(12)
        );
        WorkflowTransition completed = engine.accept(def, afterDelay.state(), approveSignal, START.plusSeconds(12));
        assertEquals(ExecutionStatus.COMPLETED, completed.state().status());
        assertEquals("W1|YES", completed.state().result());

        WorkflowTransition dup = engine.accept(def, completed.state(), approveSignal, START.plusSeconds(13));
        assertEquals(SignalDisposition.DUPLICATE, dup.signalDisposition());
    }

    @Test
    void handlesStaleTimersRetryPastDeadlineAndWaitDeadlineTimeout() {
        WorkflowBuilder<String> builder = WorkflowBuilder.create(new Workflow("timer-edges", 1, 1), String.class);
        StepRef<String> workRef = builder.step("work", CREATE_A)
                .timeout(Duration.ofSeconds(5))
                .retry(RetryPolicy.fixed(3, Duration.ofSeconds(10)))
                .input(ctx -> ctx.input());
        StepRef<String> waitRef = builder.waitFor("wait", "sig.ready", String.class, Duration.ofSeconds(10));
        WorkflowDefinition<String, String> def = builder.returns(String.class, ctx -> ctx.get(workRef) + ctx.get(waitRef));

        WorkflowTransitionEngine engine = WorkflowTransitionEngineFactory.create();
        WorkflowTransition started = engine.start(def, "exec-timer-1", "tenant-1", 1, "in", START);
        WorkflowTimerIntent deadlineIntent = started.timers().get(0);

        WorkflowTimer earlyTimer = toTimer(deadlineIntent);
        WorkflowTransition earlyResult = engine.onTimer(def, started.state(), earlyTimer, START.plusSeconds(1));
        assertEquals(SignalDisposition.IGNORED_STALE, earlyResult.signalDisposition());

        WorkflowTimer wrongGeneration = new WorkflowTimer(
                deadlineIntent.nodeId(),
                deadlineIntent.logicalOperationId(),
                deadlineIntent.purpose(),
                deadlineIntent.generation() + 1,
                deadlineIntent.dueAt(),
                deadlineIntent.phase()
        );
        WorkflowTransition staleGenResult = engine.onTimer(def, started.state(), wrongGeneration, START.plusSeconds(6));
        assertEquals(SignalDisposition.IGNORED_STALE, staleGenResult.signalDisposition());

        WorkflowSignal retryableFail = failed(
                "t-f1", "exec-timer-1", started.dispatches().get(0), WorkflowFailureClassification.RETRYABLE, "slow"
        );
        WorkflowTransition retryWait = engine.accept(def, started.state(), retryableFail, START.plusSeconds(1));
        WorkflowTimerIntent retryIntent = retryWait.timers().stream()
                .filter(timer -> timer.purpose() == TimerPurpose.RETRY)
                .findFirst()
                .orElseThrow();
        WorkflowTimer retryTimer = toTimer(retryIntent);
        WorkflowTransition expiredRetry = engine.onTimer(def, retryWait.state(), retryTimer, START.plusSeconds(12));
        assertEquals(ExecutionStatus.NEEDS_ATTENTION, expiredRetry.state().status());
        assertEquals(NodeExecutionStatus.UNKNOWN, expiredRetry.state().node("work").status());

        WorkflowTransition startedWait = engine.start(def, "exec-timer-2", "tenant-1", 1, "in", START);
        WorkflowSignal workOk = succeeded("t-s1", "exec-timer-2", startedWait.dispatches().get(0), "W1");
        WorkflowTransition waiting = engine.accept(def, startedWait.state(), workOk, START.plusSeconds(1));
        WorkflowTimer waitDeadline = toTimer(waiting.timers().get(0));
        WorkflowTransition waitTimedOut = engine.onTimer(def, waiting.state(), waitDeadline, START.plusSeconds(15));
        assertEquals(ExecutionStatus.NEEDS_ATTENTION, waitTimedOut.state().status());
        assertEquals(NodeExecutionStatus.UNKNOWN, waitTimedOut.state().node("wait").status());
        assertTrue(waitTimedOut.dispatches().isEmpty());
    }

    @Test
    void escalatesIrreversibleAndMissingSubsumedParentToNeedsAttention() {
        WorkflowStepDescriptor<String, String, Void> irreversibleStep =
                WorkflowStepDescriptor.irreversible("billing.charge", String.class, String.class);
        WorkflowStepDescriptor<String, String, Void> subsumedStep =
                WorkflowStepDescriptor.subsumed("resource.tag", String.class, String.class);

        WorkflowBuilder<String> irrevBuilder = WorkflowBuilder.create(new Workflow("irrev", 1, 1), String.class);
        StepRef<String> chargeRef = irrevBuilder.step("charge", irreversibleStep).input(ctx -> ctx.input());
        irrevBuilder.step("ship", CREATE_B).input(ctx -> ctx.get(chargeRef));
        WorkflowDefinition<String, String> irrevDef = irrevBuilder.returns(String.class, ctx -> ctx.get(chargeRef));

        WorkflowTransitionEngine engine = WorkflowTransitionEngineFactory.create();
        WorkflowTransition i1 = engine.start(irrevDef, "exec-irrev", "tenant-1", 1, "ord", START);
        WorkflowSignal chargeOk = succeeded("i-m1", "exec-irrev", i1.dispatches().get(0), "ch-1");
        WorkflowTransition i2 = engine.accept(irrevDef, i1.state(), chargeOk, START.plusSeconds(1));
        WorkflowSignal shipFail = failed(
                "i-m2", "exec-irrev", i2.dispatches().get(0), WorkflowFailureClassification.NON_RETRYABLE, "no carrier"
        );
        WorkflowTransition i3 = engine.accept(irrevDef, i2.state(), shipFail, START.plusSeconds(2));
        assertEquals(ExecutionStatus.NEEDS_ATTENTION, i3.state().status());
        assertTrue(i3.dispatches().isEmpty());

        WorkflowBuilder<String> subsumedBuilder = WorkflowBuilder.create(new Workflow("subsumed", 1, 1), String.class);
        StepRef<String> parentRef = subsumedBuilder.step("parent", CREATE_A)
                .when(ctx -> false)
                .input(ctx -> ctx.input());
        subsumedBuilder.step("tag", subsumedStep).undoneBy(parentRef).input(ctx -> ctx.input());
        subsumedBuilder.step("tail", CREATE_B).input(ctx -> ctx.input());
        WorkflowDefinition<String, String> subsumedDef = subsumedBuilder.returns(String.class, ctx -> ctx.input());

        WorkflowTransition s1 = engine.start(subsumedDef, "exec-sub", "tenant-1", 1, "ord", START);
        assertEquals(NodeExecutionStatus.SKIPPED, s1.state().node("parent").status());
        assertFalse(s1.state().choices().get("parent"));
        WorkflowSignal tagOk = succeeded("s-m1", "exec-sub", s1.dispatches().get(0), "tagged");
        WorkflowTransition s2 = engine.accept(subsumedDef, s1.state(), tagOk, START.plusSeconds(1));
        WorkflowSignal tailFail = failed(
                "s-m2", "exec-sub", s2.dispatches().get(0), WorkflowFailureClassification.NON_RETRYABLE, "fail"
        );
        WorkflowTransition s3 = engine.accept(subsumedDef, s2.state(), tailFail, START.plusSeconds(2));
        assertEquals(ExecutionStatus.NEEDS_ATTENTION, s3.state().status());
        assertTrue(s3.dispatches().isEmpty());
    }

    private static WorkflowSignal succeeded(String msgId, String execId, WorkflowDispatch dispatch, Object payload) {
        return new WorkflowSignal(
                msgId, execId, dispatch.nodeId(), dispatch.logicalOperationId(),
                dispatch.attemptId(), dispatch.attempt(), dispatch.phase(),
                WorkflowSignalOutcome.SUCCEEDED, payload,
                WorkflowFailureClassification.UNCLASSIFIED, null, null, 1, START
        );
    }

    private static WorkflowSignal failed(
            String msgId,
            String execId,
            WorkflowDispatch dispatch,
            WorkflowFailureClassification classification,
            String error
    ) {
        return new WorkflowSignal(
                msgId, execId, dispatch.nodeId(), dispatch.logicalOperationId(),
                dispatch.attemptId(), dispatch.attempt(), dispatch.phase(),
                WorkflowSignalOutcome.FAILED, null, classification, "ERR", error, 1, START
        );
    }

    private static WorkflowTimer toTimer(WorkflowTimerIntent intent) {
        return new WorkflowTimer(
                intent.nodeId(),
                intent.logicalOperationId(),
                intent.purpose(),
                intent.generation(),
                intent.dueAt(),
                intent.phase()
        );
    }
}
