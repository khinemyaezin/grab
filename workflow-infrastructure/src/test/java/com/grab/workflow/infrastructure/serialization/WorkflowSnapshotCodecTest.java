package com.grab.workflow.infrastructure.serialization;

import com.grab.framework.id.Id;
import com.grab.framework.id.impl.CommonId;
import com.grab.workflow.infrastructure.entity.WorkflowExecutionEntity;
import com.grab.workflow.infrastructure.entity.WorkflowNodeExecutionEntity;
import io.workflow.domain.core.identity.Workflow;
import io.workflow.domain.core.identity.WorkflowUnit;
import io.workflow.domain.core.status.ExecutionStatus;
import io.workflow.domain.core.status.NodeExecutionStatus;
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
import io.workflow.domain.engine.state.NodeExecution;
import io.workflow.domain.engine.state.WorkflowExecutionState;
import io.workflow.domain.engine.state.WorkflowTransition;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class WorkflowSnapshotCodecTest {

    private static final Instant NOW = Instant.parse("2026-12-06T00:00:00Z");
    private static final Workflow IDENTITY = new Workflow("snapshot-builder", 1, 1);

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

    private final JacksonWorkflowPayloadCodec payloadCodec = new JacksonWorkflowPayloadCodec();
    private final WorkflowSnapshotCodec snapshotCodec = new WorkflowSnapshotCodec(payloadCodec);
    private final WorkflowTransitionEngine engine = WorkflowTransitionEngineFactory.create();

    @Test
    void restoresInFlightAndCompletedSnapshotsWithCleanNodeIds() {
        WorkflowBuilder<FlowInput> wf = WorkflowBuilder.create(IDENTITY, FlowInput.class);
        StepRef<CreatedItem> created = wf.step("create", CREATE)
                .input(ctx -> ctx.input().merchantId());
        wf.step("attach", ATTACH)
                .when(ctx -> ctx.input().attach())
                .undoneBy(created)
                .input(ctx -> ctx.get(created).itemId());
        ParallelScope<FlowInput> post = wf.parallel("post-create");
        StepRef<Id> priceRef = post.step("price", PRICE)
                .input(ctx -> ctx.get(created).itemId());
        post.step("notify", NOTIFY)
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
                success("m3", notifyDispatch, WorkflowUnit.INSTANCE),
                NOW.plusSeconds(3)
        );

        WorkflowExecutionEntity doneEntity = toExecutionEntity(completed.state());
        List<WorkflowNodeExecutionEntity> doneRows = toNodeEntities(completed.state());
        WorkflowExecutionState restoredDone = snapshotCodec.restore(doneEntity, doneRows, definition);

        assertEquals(ExecutionStatus.COMPLETED, restoredDone.status());
        assertEquals(NodeExecutionStatus.SUCCEEDED, restoredDone.node("notify").status());
        assertEquals(new FlowResult(itemId, priceId), restoredDone.result());
    }

    @Test
    void restore_bigDecimalScaleAndAdditiveNullField_restoresWithoutFalseMismatch() {
        WorkflowStepDescriptor<PricePayload, PricePayload, Void> priceStep =
                WorkflowStepDescriptor.assertion("price.check", PricePayload.class, PricePayload.class);
        WorkflowBuilder<PricePayload> wf = WorkflowBuilder.create(new Workflow("price-snap", 1, 1), PricePayload.class);
        StepRef<PricePayload> stepRef = wf.step("check", priceStep).input(ctx -> ctx.input());
        WorkflowDefinition<PricePayload, PricePayload> definition = wf.returns(
                PricePayload.class,
                ctx -> ctx.get(stepRef)
        );

        WorkflowTransition started = engine.start(
                definition,
                "exec-price-1",
                "merchant-1",
                1,
                new PricePayload(new BigDecimal("10.00"), null),
                NOW
        );
        WorkflowExecutionEntity entity = toExecutionEntity(started.state());
        List<WorkflowNodeExecutionEntity> rows = toNodeEntities(started.state());
        WorkflowNodeExecutionEntity checkRow = findRow(rows, "check");
        checkRow.setInputJson("{\"amount\":10.0}");

        WorkflowExecutionState restored = snapshotCodec.restore(entity, rows, definition);
        PricePayload restoredInput = (PricePayload) restored.node("check").input();
        assertEquals(0, new BigDecimal("10.00").compareTo(restoredInput.amount()));
        assertNull(restoredInput.label());
    }

    private WorkflowExecutionEntity toExecutionEntity(WorkflowExecutionState state) {
        WorkflowExecutionEntity entity = WorkflowExecutionEntity.empty();
        entity.setId(state.executionId());
        entity.setDefinitionName(state.workflowName());
        entity.setDefinitionVersion(state.definitionVersion());
        entity.setPayloadVersion(state.payloadVersion());
        entity.setCallerScope(state.callerScope());
        entity.setStatus(state.status());
        entity.setInputJson(writeJson(state.input()));
        entity.setResultJson(writeJson(state.result()));
        entity.setOutputsJson(writeJson(state.outputs()));
        entity.setChoicesJson(writeJson(state.choices()));
        entity.setAcceptedSignalsJson(writeJson(state.acceptedSignals()));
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
        entity.setInputJson(writeJson(node.input()));
        entity.setOutputJson(writeJson(node.output()));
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

    public record PricePayload(BigDecimal amount, String label) {
    }
}
