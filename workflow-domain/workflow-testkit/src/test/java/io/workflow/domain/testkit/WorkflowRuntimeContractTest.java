package io.workflow.domain.testkit;

import io.workflow.domain.core.exception.WorkflowAuthorizationException;
import io.workflow.domain.core.exception.WorkflowIdempotencyConflictException;
import io.workflow.domain.core.identity.Workflow;
import io.workflow.domain.core.status.ExecutionStatus;
import io.workflow.domain.core.status.SignalDisposition;
import io.workflow.domain.core.status.WorkflowFailureClassification;
import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.core.status.WorkflowSignalOutcome;
import io.workflow.domain.definition.dsl.WorkflowBuilder;
import io.workflow.domain.definition.model.StepRef;
import io.workflow.domain.definition.model.WorkflowDefinition;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.engine.message.WorkflowDispatch;
import io.workflow.domain.engine.message.WorkflowSignal;
import io.workflow.domain.engine.message.WorkflowTimer;
import io.workflow.domain.engine.message.WorkflowTimerIntent;
import io.workflow.domain.participant.handler.CompensableStepHandler;
import io.workflow.domain.participant.handler.StepCall;
import io.workflow.domain.participant.handler.WorkflowStepHandler;
import io.workflow.domain.participant.receipt.WorkflowStepReceipt;
import io.workflow.domain.runtime.port.RuntimeOperationResult;
import io.workflow.domain.runtime.port.RuntimeSignalResult;
import io.workflow.domain.runtime.port.RuntimeStartResult;
import io.workflow.domain.runtime.port.StartWorkflowCommand;
import io.workflow.domain.runtime.port.WorkflowExecutionStarter;
import io.workflow.domain.runtime.port.WorkflowSignalIngress;
import io.workflow.domain.runtime.port.WorkflowTimerProcessor;
import io.workflow.domain.runtime.spi.timer.WorkflowTimerClaim;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorkflowRuntimeContractTest {

    private static final Instant T0 = Instant.parse("2026-01-01T12:00:00Z");

    private static final WorkflowStepDescriptor<String, String, String> RESERVE_STEP =
            WorkflowStepDescriptor.compensable("stock.reserve", String.class, String.class,
                    "stock.release", String.class, (req, res) -> res);

    private static final WorkflowStepDescriptor<String, String, Void> CHECK_STEP =
            WorkflowStepDescriptor.assertion("stock.check", String.class, String.class);

    @Test
    void supportsIdempotentStartScopeAuthorizationAndSignalCompletion() {
        WorkflowTestHarness harness = new WorkflowTestHarness();
        WorkflowBuilder<String> checkoutBuilder = WorkflowBuilder.create(new Workflow("checkout", 1, 1), String.class);
        StepRef<String> reserved = checkoutBuilder.step("reserve", RESERVE_STEP).input(ctx -> ctx.input());
        WorkflowDefinition<String, String> checkoutDef = checkoutBuilder.returns(String.class, ctx -> ctx.get(reserved));
        harness.registry().register(checkoutDef);

        WorkflowBuilder<String> otherBuilder = WorkflowBuilder.create(new Workflow("other", 1, 1), String.class);
        StepRef<String> otherRef = otherBuilder.step("reserve", RESERVE_STEP).input(ctx -> ctx.input());
        harness.registry().register(otherBuilder.returns(String.class, ctx -> ctx.get(otherRef)));

        WorkflowExecutionStarter starter = harness.runtime();
        WorkflowSignalIngress signalIngress = harness.runtime();

        StartWorkflowCommand cmd = new StartWorkflowCommand("checkout", 1, 1, "tenant-a", "idem-1", "order-1", "exec-100");
        RuntimeStartResult first = starter.start(cmd, T0);
        assertFalse(first.duplicate());
        assertEquals(ExecutionStatus.RUNNING, first.execution().state().status());

        RuntimeStartResult replay = starter.start(cmd, T0.plusSeconds(1));
        assertTrue(replay.duplicate());
        assertEquals("exec-100", replay.execution().state().executionId());

        StartWorkflowCommand conflict = new StartWorkflowCommand("other", 1, 1, "tenant-a", "idem-1", "order-2", "exec-101");
        assertThrows(WorkflowIdempotencyConflictException.class, () -> starter.start(conflict, T0.plusSeconds(2)));

        WorkflowDispatch dispatch = harness.infrastructure().publishedDispatches().get(0);
        WorkflowSignal signal = new WorkflowSignal(
                "msg-1", "exec-100", dispatch.nodeId(), dispatch.logicalOperationId(),
                dispatch.attemptId(), dispatch.attempt(), WorkflowPhase.FORWARD,
                WorkflowSignalOutcome.SUCCEEDED, "res-1",
                WorkflowFailureClassification.UNCLASSIFIED, null, null, 1, T0.plusSeconds(3)
        );

        assertThrows(WorkflowAuthorizationException.class, () -> signalIngress.accept("tenant-b", signal, T0.plusSeconds(3)));

        RuntimeSignalResult accepted = signalIngress.accept("tenant-a", signal, T0.plusSeconds(3));
        assertFalse(accepted.duplicate());
        assertEquals(SignalDisposition.ACCEPTED, accepted.disposition());
        assertEquals(ExecutionStatus.COMPLETED, accepted.status());

        RuntimeSignalResult duplicateSignal = signalIngress.accept("tenant-a", signal, T0.plusSeconds(4));
        assertTrue(duplicateSignal.duplicate());
        assertEquals(SignalDisposition.DUPLICATE, duplicateSignal.disposition());
    }

    @Test
    void enforcesLspParticipantHandlersAndSegregatedStepReceipts() {
        List<String> log = new ArrayList<>();
        WorkflowStepHandler<String, String> readOnlyHandler = new WorkflowStepHandler<>() {
            @Override public WorkflowStepDescriptor<String, String, ?> descriptor() { return CHECK_STEP; }
            @Override public String invoke(String request, StepCall call) {
                log.add("check:" + request);
                return "ok";
            }
        };
        CompensableStepHandler<String, String, String> compensableHandler = new CompensableStepHandler<>() {
            @Override public WorkflowStepDescriptor<String, String, String> descriptor() { return RESERVE_STEP; }
            @Override public String invoke(String request, StepCall call) {
                log.add("reserve:" + request);
                return "res-" + request;
            }
            @Override public void compensate(String undoPayload, StepCall call) {
                log.add("release:" + undoPayload);
            }
        };

        StepCall call = new StepCall(
                "tenant-a", "exec-1", "reserve", "exec-1:forward:reserve",
                "exec-1:forward:reserve:attempt-1", 1, WorkflowPhase.FORWARD, "checkout", 1, 1
        );
        assertEquals("ok", readOnlyHandler.invoke("item-1", call));
        String reserved = compensableHandler.invoke("item-1", call);
        compensableHandler.compensate(reserved, call);
        assertEquals(List.of("check:item-1", "reserve:item-1", "release:res-item-1"), log);

        InMemoryWorkflowInfrastructure receipts = new InMemoryWorkflowInfrastructure();
        WorkflowStepReceipt receipt = new WorkflowStepReceipt(
                "exec-1:forward:reserve", "stock.reserve", WorkflowPhase.FORWARD,
                WorkflowSignalOutcome.SUCCEEDED, "\"res-item-1\"",
                WorkflowFailureClassification.UNCLASSIFIED, null, null, T0
        );
        assertTrue(receipts.saveIfAbsent(receipt));
        assertFalse(receipts.saveIfAbsent(receipt));
        assertEquals(1, receipts.deleteRecordedBefore(T0.plusSeconds(60), 10));
    }

    @Test
    void escalatesExecutionOnDeadlineTimerClaim() {
        WorkflowTestHarness harness = new WorkflowTestHarness();
        WorkflowBuilder<String> builder = WorkflowBuilder.create(new Workflow("ops-flow", 1, 1), String.class);
        StepRef<String> stepRef = builder.step("reserve", RESERVE_STEP)
                .timeout(Duration.ofSeconds(10))
                .input(ctx -> ctx.input());
        WorkflowDefinition<String, String> definition = builder.returns(String.class, ctx -> ctx.get(stepRef));
        harness.registry().register(definition);

        WorkflowExecutionStarter starter = harness.runtime();
        WorkflowTimerProcessor timerProcessor = harness.runtime();

        StartWorkflowCommand cmd = new StartWorkflowCommand(
                "ops-flow", 1, 1, "tenant-a", "ops-1", "order-1", "exec-ops-1"
        );
        starter.start(cmd, T0);
        WorkflowTimerIntent deadlineIntent = harness.infrastructure().scheduledTimers().get(0);
        WorkflowTimer deadlineTimer = new WorkflowTimer(
                deadlineIntent.nodeId(),
                deadlineIntent.logicalOperationId(),
                deadlineIntent.purpose(),
                deadlineIntent.generation(),
                deadlineIntent.dueAt(),
                deadlineIntent.phase()
        );
        WorkflowTimerClaim claim = new WorkflowTimerClaim(
                "timer-1", "exec-ops-1", deadlineTimer, "worker-1", T0.plusSeconds(60)
        );
        RuntimeOperationResult timedOut = timerProcessor.onTimer(claim, T0.plusSeconds(15));
        assertEquals(ExecutionStatus.NEEDS_ATTENTION, timedOut.status());
    }
}
