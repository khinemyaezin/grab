package com.grab.workflow.infrastructure.serialization;

import com.grab.framework.id.Id;
import com.grab.framework.id.impl.CommonId;
import com.grab.framework.workflow.ExecutionStatus;
import com.grab.framework.workflow.NodeExecution;
import com.grab.framework.workflow.NodeExecutionStatus;
import com.grab.framework.workflow.StepRef;
import com.grab.framework.workflow.WorkflowBuilder;
import com.grab.framework.workflow.WorkflowDefinition;
import com.grab.framework.workflow.WorkflowDispatch;
import com.grab.framework.workflow.WorkflowExecutionState;
import com.grab.framework.workflow.WorkflowFailureClassification;
import com.grab.framework.workflow.WorkflowIdentity;
import com.grab.framework.workflow.WorkflowPayloadCodec;
import com.grab.framework.workflow.WorkflowPhase;
import com.grab.framework.workflow.WorkflowSignal;
import com.grab.framework.workflow.WorkflowSignalOutcome;
import com.grab.framework.workflow.WorkflowStepDescriptor;
import com.grab.framework.workflow.WorkflowTransition;
import com.grab.framework.workflow.WorkflowTransitionEngine;
import com.grab.framework.workflow.WorkflowUnit;
import com.grab.workflow.infrastructure.entity.WorkflowExecutionEntity;
import com.grab.workflow.infrastructure.entity.WorkflowNodeExecutionEntity;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class WorkflowSnapshotCodecTest {

    private static final Instant NOW = Instant.parse("2026-12-06T00:00:00Z");
    private static final WorkflowIdentity IDENTITY = new WorkflowIdentity("snapshot-builder", 1, 1);

    private static final WorkflowStepDescriptor<Id, CreatedItem, DeleteItemUndo> CREATE =
            WorkflowStepDescriptor.compensable(
                    "item.create",
                    Id.class,
                    CreatedItem.class,
                    "item.delete",
                    DeleteItemUndo.class,
                    (merchantId, created) -> new DeleteItemUndo(merchantId, created.itemId())
            );
    private static final WorkflowStepDescriptor<Id, WorkflowUnit, Void> ATTACH =
            WorkflowStepDescriptor.subsumed("item.attach", Id.class, WorkflowUnit.class);
    private static final WorkflowStepDescriptor<Id, Id, DeletePriceUndo> PRICE =
            WorkflowStepDescriptor.compensable(
                    "item.price",
                    Id.class,
                    Id.class,
                    "item.unprice",
                    DeletePriceUndo.class,
                    (itemId, priceId) -> new DeletePriceUndo(priceId)
            );
    private static final WorkflowStepDescriptor<Id, WorkflowUnit, Void> NOTIFY =
            WorkflowStepDescriptor.assertion("item.notify", Id.class, WorkflowUnit.class);

    private final WorkflowPayloadCodec payloadCodec = new JacksonWorkflowPayloadCodec();
    private final WorkflowSnapshotCodec snapshotCodec = new WorkflowSnapshotCodec(payloadCodec);
    private final WorkflowTransitionEngine engine = new WorkflowTransitionEngine(new JacksonWorkflowFingerprint());

    @Test
    void restoresInFlightCompletedAndOptionalFailureSnapshotsWithCleanNodeIds() {
        WorkflowBuilder<FlowInput> wf = WorkflowBuilder.create(IDENTITY, FlowInput.class);
        StepRef<CreatedItem> created = wf.step("create", CREATE)
                .input(ctx -> ctx.input().merchantId());
        wf.step("attach", ATTACH)
                .when(ctx -> ctx.input().attach())
                .undoneBy(created)
                .input(ctx -> ctx.get(created).itemId());
        WorkflowBuilder.Wave<FlowInput> post = wf.parallel("post-create");
        StepRef<Id> priceRef = post.step("price", PRICE)
                .input(ctx -> ctx.get(created).itemId());
        post.step("notify", NOTIFY)
                .optional()
                .input(ctx -> ctx.get(created).itemId());
        WorkflowDefinition<FlowInput, FlowResult> definition = wf.returns(
                FlowResult.class,
                ctx -> new FlowResult(ctx.get(created).itemId(), ctx.get(priceRef))
        );

        Id merchantId = new CommonId("merchant-1");
        Id itemId = new CommonId("item-1");
        Id priceId = new CommonId("price-1");

        WorkflowTransition started = engine.start(
                definition,
                "exec-snap-1",
                "merchant-1",
                1,
                new FlowInput(merchantId, false),
                NOW
        );
        WorkflowDispatch createDispatch = started.dispatches().getFirst();
        WorkflowTransition afterCreate = engine.accept(
                definition,
                started.state(),
                success("m1", createDispatch, new CreatedItem(itemId)),
                NOW.plusSeconds(1)
        );

        WorkflowExecutionEntity midEntity = toExecutionEntity(afterCreate.state());
        List<WorkflowNodeExecutionEntity> midRows = toNodeEntities(afterCreate.state());
        assertNull(findRow(midRows, "snapshot-builder.root").getInputJson());
        assertNull(findRow(midRows, "snapshot-builder.root").getOutputJson());
        assertNull(findRow(midRows, "post-create").getInputJson());
        assertNull(findRow(midRows, "post-create").getOutputJson());

        WorkflowExecutionState restoredMid = snapshotCodec.restore(midEntity, midRows, definition);
        assertEquals(ExecutionStatus.RUNNING, restoredMid.status());
        assertEquals(NodeExecutionStatus.SKIPPED, restoredMid.node("attach").status());
        assertEquals(new CreatedItem(itemId), restoredMid.outputs().get("create"));

        WorkflowDispatch priceDispatch = afterCreate.dispatches().get(0);
        WorkflowDispatch notifyDispatch = afterCreate.dispatches().get(1);
        WorkflowTransition afterPrice = engine.accept(
                definition,
                restoredMid,
                success("m2", priceDispatch, priceId),
                NOW.plusSeconds(2)
        );
        WorkflowTransition completed = engine.accept(
                definition,
                afterPrice.state(),
                failure("m3", notifyDispatch),
                NOW.plusSeconds(3)
        );

        WorkflowExecutionEntity doneEntity = toExecutionEntity(completed.state());
        List<WorkflowNodeExecutionEntity> doneRows = toNodeEntities(completed.state());
        WorkflowExecutionState restoredDone = snapshotCodec.restore(doneEntity, doneRows, definition);

        assertEquals(ExecutionStatus.COMPLETED, restoredDone.status());
        assertEquals(NodeExecutionStatus.FAILED, restoredDone.node("notify").status());
        assertEquals(new FlowResult(itemId, priceId), restoredDone.result());
    }

    private WorkflowExecutionEntity toExecutionEntity(WorkflowExecutionState state) {
        WorkflowExecutionEntity entity = WorkflowExecutionEntity.empty();
        entity.setId(state.executionId());
        entity.setDefinitionName(state.workflowName());
        entity.setDefinitionVersion(state.definitionVersion());
        entity.setDefinitionFingerprint(state.definitionFingerprint());
        entity.setPayloadVersion(state.payloadVersion());
        entity.setCallerScope(state.callerScope());
        entity.setStatus(state.status());
        entity.setInputJson(writeJson(state.input()));
        entity.setResultJson(writeJson(state.result()));
        entity.setOutputsJson(writeJson(state.outputs()));
        entity.setChoicesJson(writeJson(state.choices()));
        entity.setAcceptedSignalsJson(writeJson(state.acceptedSignals()));
        entity.setCancellationRequested(state.cancellationRequested());
        entity.setFailureReason(state.failureReason());
        entity.setCreatedAt(NOW);
        entity.setUpdatedAt(NOW);
        return entity;
    }

    private List<WorkflowNodeExecutionEntity> toNodeEntities(WorkflowExecutionState state) {
        List<WorkflowNodeExecutionEntity> rows = new ArrayList<>();
        for (NodeExecution node : state.nodes().values()) {
            rows.add(toNodeEntity(state.executionId(), node));
        }
        for (NodeExecution node : state.compensationNodes().values()) {
            rows.add(toNodeEntity(state.executionId(), node));
        }
        return rows;
    }

    private WorkflowNodeExecutionEntity toNodeEntity(String executionId, NodeExecution node) {
        WorkflowNodeExecutionEntity entity = WorkflowNodeExecutionEntity.empty();
        entity.setExecutionId(executionId);
        entity.setNodeId(node.nodeId());
        entity.setBranchId(node.phase().name());
        entity.setPhase(node.phase());
        entity.setLogicalOperationId(node.logicalOperationId());
        entity.setAttemptId(node.attemptId());
        entity.setStatus(node.status());
        entity.setAttempts(node.attempts());
        entity.setReconcileAttempts(node.reconcileAttempts());
        entity.setInputJson(writeJson(node.input()));
        entity.setOutputJson(writeJson(node.output()));
        entity.setAcceptedOutcomeJson(node.acceptedFingerprint());
        entity.setNodeGeneration(node.generation());
        entity.setErrorMessage(node.error());
        entity.setDeadlineAt(node.deadline());
        entity.setRetryAt(node.retryAt());
        return entity;
    }

    private WorkflowNodeExecutionEntity findRow(List<WorkflowNodeExecutionEntity> rows, String nodeId) {
        return rows.stream().filter(row -> nodeId.equals(row.getNodeId())).findFirst().orElseThrow();
    }

    private String writeJson(Object value) {
        return value == null ? null : payloadCodec.writeTyped(value);
    }

    private static WorkflowSignal success(String messageId, WorkflowDispatch dispatch, Object payload) {
        return new WorkflowSignal(
                messageId,
                dispatch.logicalOperationId().split(":")[0],
                dispatch.nodeId(),
                dispatch.logicalOperationId(),
                dispatch.attemptId(),
                dispatch.attempt(),
                dispatch.phase(),
                WorkflowSignalOutcome.SUCCEEDED,
                payload,
                WorkflowFailureClassification.UNCLASSIFIED,
                null,
                null,
                dispatch.payloadVersion(),
                NOW
        );
    }

    private static WorkflowSignal failure(String messageId, WorkflowDispatch dispatch) {
        return new WorkflowSignal(
                messageId,
                dispatch.logicalOperationId().split(":")[0],
                dispatch.nodeId(),
                dispatch.logicalOperationId(),
                dispatch.attemptId(),
                dispatch.attempt(),
                dispatch.phase(),
                WorkflowSignalOutcome.FAILED,
                null,
                WorkflowFailureClassification.NON_RETRYABLE,
                "notify.failed",
                "notify down",
                dispatch.payloadVersion(),
                NOW
        );
    }

    public record FlowInput(Id merchantId, boolean attach) {
    }

    public record CreatedItem(Id itemId) {
    }

    public record DeleteItemUndo(Id merchantId, Id itemId) {
    }

    public record DeletePriceUndo(Id priceId) {
    }

    public record FlowResult(Id itemId, Id priceId) {
    }
}
