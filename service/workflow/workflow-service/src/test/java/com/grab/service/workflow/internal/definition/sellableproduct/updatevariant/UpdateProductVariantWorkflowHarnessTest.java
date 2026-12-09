package com.grab.service.workflow.internal.definition.sellableproduct.updatevariant;

import com.grab.service.contract.event.workflow.sellableproduct.shared.InventorySyncLineInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PricePair;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PriceRuleInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.SharedSellableProductStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.shared.SyncInventoryItemsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UpsertVariantPricesStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateProductVariantInput;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateProductVariantResult;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateProductVariantStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateVariantStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateVariantStepResult;
import io.workflow.domain.core.status.ExecutionStatus;
import io.workflow.domain.core.status.WorkflowFailureClassification;
import io.workflow.domain.core.status.WorkflowSignalOutcome;
import io.workflow.domain.engine.message.WorkflowDispatch;
import io.workflow.domain.engine.message.WorkflowSignal;
import io.workflow.domain.engine.state.WorkflowExecutionState;
import io.workflow.domain.runtime.port.RuntimeStartResult;
import io.workflow.domain.runtime.port.StartWorkflowCommand;
import io.workflow.domain.testkit.WorkflowTestHarness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UpdateProductVariantWorkflowHarnessTest {

    private static final String MERCHANT_ID = "merchant-1";
    private static final String ACTOR_ID = "actor-1";
    private static final Instant NOW = Instant.parse("2026-12-08T00:00:00Z");

    private WorkflowTestHarness harness;
    private UpdateProductVariantWorkflowProvider provider;

    @BeforeEach
    void setUp() {
        harness = new WorkflowTestHarness();
        provider = new UpdateProductVariantWorkflowProvider();
        harness.registry().register(provider);
    }

    @Test
    void updatesVariantThenSyncsPriceAndInventoryInParallel() {
        String executionId = "exec-var-update-1";
        UpdateProductVariantInput input = new UpdateProductVariantInput(
                MERCHANT_ID,
                ACTOR_ID,
                "prod-100",
                "var-100",
                "SKU-1-NEW",
                true,
                new UpdateProductVariantInput.PriceInput(
                        "Retail",
                        "USD",
                        new BigDecimal("19.50"),
                        null,
                        null,
                        List.of()
                ),
                List.of(new InventorySyncLineInput(
                        "SKU-1-NEW",
                        "loc-1",
                        null,
                        "CREATE",
                        new InventorySyncLineInput.CreateInventoryInput(15, 2, 5, 10, 100),
                        null
                ))
        );

        StartWorkflowCommand startCommand = new StartWorkflowCommand(
                UpdateProductVariantStepDescriptors.WORKFLOW_NAME,
                UpdateProductVariantStepDescriptors.WORKFLOW_VERSION,
                UpdateProductVariantStepDescriptors.PAYLOAD_VERSION,
                MERCHANT_ID,
                "idem-var-1",
                input,
                executionId
        );
        RuntimeStartResult started = harness.runtime().start(startCommand, NOW);
        assertThat(started.execution().state().status()).isEqualTo(ExecutionStatus.RUNNING);

        int cursor = 0;
        List<WorkflowDispatch> wave1 = newDispatches(cursor);
        cursor += wave1.size();
        assertThat(wave1).hasSize(1);
        WorkflowDispatch updateVariantDispatch = wave1.get(0);
        assertThat(updateVariantDispatch.operation()).isEqualTo(UpdateProductVariantStepDescriptors.OP_UPDATE_VARIANT);
        UpdateVariantStepRequest req = (UpdateVariantStepRequest) updateVariantDispatch.input();
        assertThat(req.variantId()).isEqualTo("var-100");
        assertThat(req.sku()).isEqualTo("SKU-1-NEW");
        succeed(executionId, updateVariantDispatch, new UpdateVariantStepResult(
                "prod-100",
                "var-100",
                "SKU-1-NEW",
                "ACTIVE"
        ));

        List<WorkflowDispatch> wave2 = newDispatches(cursor);
        Set<String> wave2Ops = wave2.stream().map(WorkflowDispatch::operation).collect(java.util.stream.Collectors.toSet());
        assertThat(wave2Ops).containsExactlyInAnyOrder(
                SharedSellableProductStepDescriptors.OP_UPSERT_VARIANT_PRICES,
                SharedSellableProductStepDescriptors.OP_SYNC_INVENTORY_ITEMS
        );

        succeed(executionId, findByOp(wave2, SharedSellableProductStepDescriptors.OP_UPSERT_VARIANT_PRICES),
                new UpsertVariantPricesStepResult(List.of(
                        new PricePair("var-100", "SKU-1-NEW", "ps-200")
                )));
        succeed(executionId, findByOp(wave2, SharedSellableProductStepDescriptors.OP_SYNC_INVENTORY_ITEMS),
                new SyncInventoryItemsStepResult(List.of("inv-200")));

        WorkflowExecutionState finalState = loadState(executionId);
        assertThat(finalState.status()).isEqualTo(ExecutionStatus.COMPLETED);
        UpdateProductVariantResult result = (UpdateProductVariantResult) finalState.result();
        assertThat(result.productId()).isEqualTo("prod-100");
        assertThat(result.variantId()).isEqualTo("var-100");
        assertThat(result.sku()).isEqualTo("SKU-1-NEW");
        assertThat(result.variantUpdated()).isTrue();
        assertThat(result.pricePair()).isEqualTo(
                new PricePair("var-100", "SKU-1-NEW", "ps-200")
        );
        assertThat(result.inventoryItemIds()).containsExactly("inv-200");
    }

    @Test
    void validateStart_rejectsInvalidPriceAndInventoryLines() {
        UpdateProductVariantInput badPriceRange = new UpdateProductVariantInput(
                MERCHANT_ID,
                ACTOR_ID,
                "prod-100",
                "var-100",
                "SKU-1",
                true,
                new UpdateProductVariantInput.PriceInput(
                        "Retail",
                        "USD",
                        BigDecimal.TEN,
                        5,
                        2,
                        List.of(new PriceRuleInput("region", "US", "EQ", 1))
                ),
                List.of()
        );
        assertThatThrownBy(() -> provider.validateStart(MERCHANT_ID, badPriceRange))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("minQuantity must not exceed maxQuantity");

        UpdateProductVariantInput unsupportedOp = new UpdateProductVariantInput(
                MERCHANT_ID,
                ACTOR_ID,
                "prod-100",
                "var-100",
                "SKU-1",
                true,
                null,
                List.of(new InventorySyncLineInput(
                        "SKU-1",
                        "loc-1",
                        null,
                        "UNKNOWN_OP",
                        null,
                        null
                ))
        );
        assertThatThrownBy(() -> provider.validateStart(MERCHANT_ID, unsupportedOp))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unsupported inventory line op");

        UpdateProductVariantInput duplicateAdjust = new UpdateProductVariantInput(
                MERCHANT_ID,
                ACTOR_ID,
                "prod-100",
                "var-100",
                "SKU-1",
                true,
                null,
                List.of(
                        new InventorySyncLineInput(
                                "SKU-1",
                                "loc-1",
                                "inv-1",
                                "ADJUST",
                                null,
                                new InventorySyncLineInput.AdjustInventoryInput(5, "CORRECTION")
                        ),
                        new InventorySyncLineInput(
                                "SKU-1",
                                "loc-1",
                                "inv-1",
                                "ADJUST",
                                null,
                                new InventorySyncLineInput.AdjustInventoryInput(10, "CORRECTION")
                        )
                )
        );
        assertThatThrownBy(() -> provider.validateStart(MERCHANT_ID, duplicateAdjust))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Duplicate inventory ADJUST line");
    }

    private List<WorkflowDispatch> newDispatches(int cursor) {
        List<WorkflowDispatch> all = harness.infrastructure().publishedDispatches();
        return List.copyOf(all.subList(cursor, all.size()));
    }

    private WorkflowExecutionState loadState(String executionId) {
        return harness.executionStore().find(executionId, provider.definition()).orElseThrow().state();
    }

    private static WorkflowDispatch findByOp(List<WorkflowDispatch> dispatches, String operation) {
        for (WorkflowDispatch dispatch : dispatches) {
            if (operation.equals(dispatch.operation())) {
                return dispatch;
            }
        }
        throw new AssertionError("Missing dispatch for operation " + operation);
    }

    private void succeed(String executionId, WorkflowDispatch dispatch, Object payload) {
        WorkflowSignal signal = new WorkflowSignal(
                UUID.randomUUID().toString(),
                executionId,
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
        harness.runtime().accept(MERCHANT_ID, signal, NOW);
    }
}
