package com.grab.service.workflow.internal.definition.sellableproduct.updatevariant;

import com.grab.service.contract.event.workflow.sellableproduct.create.CreateInventoryItemsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.create.DiscontinueInventoryUndo;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AdjustInventoryItemsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AdjustInventoryItemsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AssertStockPathsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.InventorySyncLineInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PricePair;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PriceRuleInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.RevertVariantPricesUndo;
import com.grab.service.contract.event.workflow.sellableproduct.shared.SharedSellableProductStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UpsertVariantPricesStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.AssertVariantUpdatableStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.AssertVariantUpdatableStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.RestoreVariantUndo;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateProductVariantInput;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateProductVariantResult;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateProductVariantStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateVariantStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateVariantStepResult;
import io.workflow.domain.core.identity.WorkflowUnit;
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
import java.util.stream.Collectors;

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
                null,
                null,
                "SKU-1-NEW",
                null,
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
                )),
                List.of(),
                List.of()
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
        List<WorkflowDispatch> wave0 = newDispatches(cursor);
        cursor += wave0.size();
        assertThat(wave0).hasSize(1);
        WorkflowDispatch assertDispatch = wave0.getFirst();
        assertThat(assertDispatch.operation()).isEqualTo(UpdateProductVariantStepDescriptors.OP_ASSERT_VARIANT_UPDATABLE);
        AssertVariantUpdatableStepRequest assertReq = (AssertVariantUpdatableStepRequest) assertDispatch.input();
        assertThat(assertReq.productId()).isEqualTo("prod-100");
        assertThat(assertReq.variantId()).isEqualTo("var-100");
        assertThat(assertReq.targetSku()).isEqualTo("SKU-1-NEW");
        succeed(executionId, assertDispatch, new AssertVariantUpdatableStepResult(
                "prod-100",
                "var-100",
                "SKU-1-OLD",
                false,
                List.of()
        ));

        List<WorkflowDispatch> wave1 = newDispatches(cursor);
        cursor += wave1.size();
        assertThat(wave1).hasSize(1);
        WorkflowDispatch updateVariantDispatch = wave1.getFirst();
        assertThat(updateVariantDispatch.operation()).isEqualTo(UpdateProductVariantStepDescriptors.OP_UPDATE_VARIANT);
        UpdateVariantStepRequest req = (UpdateVariantStepRequest) updateVariantDispatch.input();
        assertThat(req.variantId()).isEqualTo("var-100");
        assertThat(req.sku()).isEqualTo("SKU-1-NEW");
        succeed(executionId, updateVariantDispatch, new UpdateVariantStepResult(
                "prod-100",
                "var-100",
                "SKU-1-NEW",
                null,
                "ACTIVE",
                "SKU-1-OLD",
                null,
                false
        ));

        List<WorkflowDispatch> wave2 = newDispatches(cursor);
        cursor += wave2.size();
        Set<String> wave2Ops = wave2.stream().map(WorkflowDispatch::operation).collect(Collectors.toSet());
        assertThat(wave2Ops).containsExactlyInAnyOrder(
                SharedSellableProductStepDescriptors.OP_UPSERT_VARIANT_PRICES,
                SharedSellableProductStepDescriptors.OP_CREATE_INVENTORY_ITEMS
        );

        succeed(executionId, findByOp(wave2, SharedSellableProductStepDescriptors.OP_UPSERT_VARIANT_PRICES),
                new UpsertVariantPricesStepResult(List.of(
                        new PricePair("var-100", "SKU-1-NEW", "ps-200")
                )));
        succeed(executionId, findByOp(wave2, SharedSellableProductStepDescriptors.OP_CREATE_INVENTORY_ITEMS),
                new CreateInventoryItemsStepResult(List.of("inv-200")));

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
    void checksStockPathsInWave0bAndExecutesAdjustPivotInWave3() {
        String executionId = "exec-var-adjust-1";
        UpdateProductVariantInput input = new UpdateProductVariantInput(
                MERCHANT_ID,
                ACTOR_ID,
                "prod-100",
                "var-100",
                null,
                null,
                "SKU-1-NEW",
                null,
                true,
                new UpdateProductVariantInput.PriceInput(
                        "Retail",
                        "USD",
                        new BigDecimal("19.50"),
                        null,
                        null,
                        List.of()
                ),
                List.of(
                        new InventorySyncLineInput(
                                "SKU-1-NEW",
                                "loc-1",
                                null,
                                "CREATE",
                                new InventorySyncLineInput.CreateInventoryInput(15, 2, 5, 10, 100),
                                null
                        ),
                        new InventorySyncLineInput(
                                null,
                                "loc-2",
                                "inv-existing",
                                "ADJUST",
                                null,
                                new InventorySyncLineInput.AdjustInventoryInput(20, "FOUND")
                        )
                ),
                List.of(),
                List.of()
        );

        StartWorkflowCommand startCommand = new StartWorkflowCommand(
                UpdateProductVariantStepDescriptors.WORKFLOW_NAME,
                UpdateProductVariantStepDescriptors.WORKFLOW_VERSION,
                UpdateProductVariantStepDescriptors.PAYLOAD_VERSION,
                MERCHANT_ID,
                "idem-var-adjust-1",
                input,
                executionId
        );
        harness.runtime().start(startCommand, NOW);

        int cursor = 0;
        List<WorkflowDispatch> wave0a = newDispatches(cursor);
        cursor += wave0a.size();
        assertThat(wave0a).hasSize(1);
        succeed(executionId, wave0a.getFirst(), new AssertVariantUpdatableStepResult(
                "prod-100",
                "var-100",
                "SKU-1-OLD",
                false,
                List.of("ch-1")
        ));

        List<WorkflowDispatch> wave0b = newDispatches(cursor);
        cursor += wave0b.size();
        assertThat(wave0b).hasSize(1);
        WorkflowDispatch stockPathDispatch = wave0b.getFirst();
        assertThat(stockPathDispatch.operation()).isEqualTo(SharedSellableProductStepDescriptors.OP_ASSERT_STOCK_PATHS);
        AssertStockPathsStepRequest stockReq = (AssertStockPathsStepRequest) stockPathDispatch.input();
        assertThat(stockReq.salesChannelIds()).containsExactly("ch-1");
        assertThat(stockReq.trackedSkus()).containsExactly("SKU-1-NEW");
        succeed(executionId, stockPathDispatch, WorkflowUnit.INSTANCE);

        List<WorkflowDispatch> wave1 = newDispatches(cursor);
        cursor += wave1.size();
        succeed(executionId, findByOp(wave1, UpdateProductVariantStepDescriptors.OP_UPDATE_VARIANT),
                new UpdateVariantStepResult("prod-100", "var-100", "SKU-1-NEW", null, "ACTIVE", "SKU-1-OLD", null, false));

        List<WorkflowDispatch> wave2 = newDispatches(cursor);
        cursor += wave2.size();
        succeed(executionId, findByOp(wave2, SharedSellableProductStepDescriptors.OP_UPSERT_VARIANT_PRICES),
                new UpsertVariantPricesStepResult(List.of(new PricePair("var-100", "SKU-1-NEW", "ps-200"))));
        succeed(executionId, findByOp(wave2, SharedSellableProductStepDescriptors.OP_CREATE_INVENTORY_ITEMS),
                new CreateInventoryItemsStepResult(List.of("inv-200")));

        List<WorkflowDispatch> wave3 = newDispatches(cursor);
        assertThat(wave3).hasSize(1);
        WorkflowDispatch adjustDispatch = wave3.getFirst();
        assertThat(adjustDispatch.operation()).isEqualTo(SharedSellableProductStepDescriptors.OP_ADJUST_INVENTORY_ITEMS);
        AdjustInventoryItemsStepRequest adjustReq = (AdjustInventoryItemsStepRequest) adjustDispatch.input();
        assertThat(adjustReq.lines())
                .singleElement()
                .satisfies(line -> {
                    assertThat(line.inventoryItemId()).isEqualTo("inv-existing");
                    assertThat(line.newOnHandQuantity()).isEqualTo(20);
                    assertThat(line.reason()).isEqualTo("FOUND");
                });
        succeed(executionId, adjustDispatch, new AdjustInventoryItemsStepResult(List.of("inv-existing")));

        WorkflowExecutionState finalState = loadState(executionId);
        assertThat(finalState.status()).isEqualTo(ExecutionStatus.COMPLETED);
        UpdateProductVariantResult result = (UpdateProductVariantResult) finalState.result();
        assertThat(result.inventoryItemIds()).containsExactly("inv-200", "inv-existing");
    }

    @Test
    void failsFastInWave0WhenVariantAssertionFailsWithoutMutatingAnything() {
        String executionId = "exec-var-fail-w0";
        UpdateProductVariantInput input = new UpdateProductVariantInput(
                MERCHANT_ID,
                ACTOR_ID,
                "prod-100",
                "var-100",
                null,
                null,
                "SKU-TAKEN",
                null,
                false,
                null,
                List.of(),
                List.of(),
                List.of()
        );
        StartWorkflowCommand startCommand = new StartWorkflowCommand(
                UpdateProductVariantStepDescriptors.WORKFLOW_NAME,
                UpdateProductVariantStepDescriptors.WORKFLOW_VERSION,
                UpdateProductVariantStepDescriptors.PAYLOAD_VERSION,
                MERCHANT_ID,
                "idem-var-fail-w0",
                input,
                executionId
        );
        harness.runtime().start(startCommand, NOW);

        List<WorkflowDispatch> wave0 = newDispatches(0);
        assertThat(wave0).hasSize(1);
        failNonRetryable(executionId, wave0.getFirst(), "SKU already exists");

        WorkflowExecutionState finalState = loadState(executionId);
        assertThat(finalState.status()).isEqualTo(ExecutionStatus.COMPENSATED);
        assertThat(harness.infrastructure().publishedDispatches()).hasSize(1);
    }

    @Test
    void failsWave0bStockPathsWhenEnablingManageInventoryOnPublishedVariantWithoutMutating() {
        String executionId = "exec-var-fail-w0b";
        UpdateProductVariantInput input = new UpdateProductVariantInput(
                MERCHANT_ID,
                ACTOR_ID,
                "prod-100",
                "var-100",
                null,
                null,
                "SKU-1-NEW",
                null,
                true,
                null,
                List.of(),
                List.of(),
                List.of()
        );
        StartWorkflowCommand startCommand = new StartWorkflowCommand(
                UpdateProductVariantStepDescriptors.WORKFLOW_NAME,
                UpdateProductVariantStepDescriptors.WORKFLOW_VERSION,
                UpdateProductVariantStepDescriptors.PAYLOAD_VERSION,
                MERCHANT_ID,
                "idem-var-fail-w0b",
                input,
                executionId
        );
        harness.runtime().start(startCommand, NOW);

        int cursor = 0;
        List<WorkflowDispatch> wave0a = newDispatches(cursor);
        cursor += wave0a.size();
        succeed(executionId, wave0a.getFirst(), new AssertVariantUpdatableStepResult(
                "prod-100",
                "var-100",
                "SKU-1-OLD",
                false,
                List.of("ch-1")
        ));

        List<WorkflowDispatch> wave0b = newDispatches(cursor);
        assertThat(wave0b).hasSize(1);
        assertThat(wave0b.getFirst().operation()).isEqualTo(SharedSellableProductStepDescriptors.OP_ASSERT_STOCK_PATHS);
        failNonRetryable(executionId, wave0b.getFirst(), "No stock location linked to channel");

        WorkflowExecutionState finalState = loadState(executionId);
        assertThat(finalState.status()).isEqualTo(ExecutionStatus.COMPENSATED);
        assertThat(harness.infrastructure().publishedDispatches()).hasSize(2);
    }

    @Test
    void failsPreFlightWhenPublishingVariantOnUnpublishableProduct() {
        String executionId = "exec-var-fail-unpublishable";
        UpdateProductVariantInput input = new UpdateProductVariantInput(
                MERCHANT_ID,
                ACTOR_ID,
                "prod-100",
                "var-100",
                null,
                null,
                "SKU-1",
                null,
                false,
                null,
                List.of(),
                List.of("ch-web"),
                List.of()
        );
        StartWorkflowCommand startCommand = new StartWorkflowCommand(
                UpdateProductVariantStepDescriptors.WORKFLOW_NAME,
                UpdateProductVariantStepDescriptors.WORKFLOW_VERSION,
                UpdateProductVariantStepDescriptors.PAYLOAD_VERSION,
                MERCHANT_ID,
                "idem-var-fail-pub",
                input,
                executionId
        );
        harness.runtime().start(startCommand, NOW);

        List<WorkflowDispatch> wave0 = newDispatches(0);
        WorkflowDispatch assertPublishable = findByOp(
                wave0,
                SharedSellableProductStepDescriptors.OP_ASSERT_PRODUCT_PUBLISHABLE
        );
        WorkflowDispatch assertVariant = findByOp(
                wave0,
                UpdateProductVariantStepDescriptors.OP_ASSERT_VARIANT_UPDATABLE
        );
        WorkflowDispatch assertChannels = findByOp(
                wave0,
                SharedSellableProductStepDescriptors.OP_ASSERT_PUBLICATION_TARGETS
        );

        failNonRetryable(executionId, assertPublishable, "Product is not eligible for publication: prod-100");
        succeed(executionId, assertVariant, new AssertVariantUpdatableStepResult(
                "prod-100",
                "var-100",
                "SKU-1",
                false,
                List.of()
        ));
        succeed(executionId, assertChannels, WorkflowUnit.INSTANCE);

        WorkflowExecutionState finalState = loadState(executionId);
        assertThat(finalState.status()).isEqualTo(ExecutionStatus.COMPENSATED);
        assertThat(harness.infrastructure().publishedDispatches()).hasSize(3);
    }

    @Test
    void compensatesWave2AndWave1WhenAdjustPivotFailsInWave3() {
        String executionId = "exec-var-compensate-w3";
        UpdateProductVariantInput input = new UpdateProductVariantInput(
                MERCHANT_ID,
                ACTOR_ID,
                "prod-100",
                "var-100",
                null,
                null,
                "SKU-1-NEW",
                null,
                true,
                new UpdateProductVariantInput.PriceInput(
                        "Retail",
                        "USD",
                        new BigDecimal("19.50"),
                        null,
                        null,
                        List.of()
                ),
                List.of(
                        new InventorySyncLineInput(
                                "SKU-1-NEW",
                                "loc-1",
                                null,
                                "CREATE",
                                new InventorySyncLineInput.CreateInventoryInput(15, 2, 5, 10, 100),
                                null
                        ),
                        new InventorySyncLineInput(
                                null,
                                "loc-2",
                                "inv-existing",
                                "ADJUST",
                                null,
                                new InventorySyncLineInput.AdjustInventoryInput(20, "FOUND")
                        )
                ),
                List.of(),
                List.of()
        );

        StartWorkflowCommand startCommand = new StartWorkflowCommand(
                UpdateProductVariantStepDescriptors.WORKFLOW_NAME,
                UpdateProductVariantStepDescriptors.WORKFLOW_VERSION,
                UpdateProductVariantStepDescriptors.PAYLOAD_VERSION,
                MERCHANT_ID,
                "idem-var-comp-1",
                input,
                executionId
        );
        harness.runtime().start(startCommand, NOW);

        int cursor = 0;
        List<WorkflowDispatch> wave0 = newDispatches(cursor);
        cursor += wave0.size();
        succeed(executionId, wave0.getFirst(), new AssertVariantUpdatableStepResult(
                "prod-100",
                "var-100",
                "SKU-1-OLD",
                false,
                List.of()
        ));

        List<WorkflowDispatch> wave1 = newDispatches(cursor);
        cursor += wave1.size();
        succeed(executionId, findByOp(wave1, UpdateProductVariantStepDescriptors.OP_UPDATE_VARIANT),
                new UpdateVariantStepResult("prod-100", "var-100", "SKU-1-NEW", null, "ACTIVE", "SKU-1-OLD", null, false));

        List<WorkflowDispatch> wave2 = newDispatches(cursor);
        cursor += wave2.size();
        UpsertVariantPricesStepResult.PriceCompensationEntry compEntry =
                new UpsertVariantPricesStepResult.PriceCompensationEntry(
                        "var-100",
                        "SKU-1-NEW",
                        "ps-200",
                        false,
                        false,
                        "price-new",
                        "price-old",
                        "Old Retail",
                        "USD",
                        new BigDecimal("15.00"),
                        null,
                        null,
                        List.of()
                );
        succeed(executionId, findByOp(wave2, SharedSellableProductStepDescriptors.OP_UPSERT_VARIANT_PRICES),
                new UpsertVariantPricesStepResult(
                        List.of(new PricePair("var-100", "SKU-1-NEW", "ps-200")),
                        List.of(compEntry)
                ));
        succeed(executionId, findByOp(wave2, SharedSellableProductStepDescriptors.OP_CREATE_INVENTORY_ITEMS),
                new CreateInventoryItemsStepResult(List.of("inv-200")));

        List<WorkflowDispatch> wave3 = newDispatches(cursor);
        cursor += wave3.size();
        WorkflowDispatch adjustDispatch = findByOp(wave3, SharedSellableProductStepDescriptors.OP_ADJUST_INVENTORY_ITEMS);
        failNonRetryable(executionId, adjustDispatch, "Insufficient stock");

        List<WorkflowDispatch> compWave1 = newDispatches(cursor);
        cursor += compWave1.size();
        Set<String> compWave1Ops = compWave1.stream().map(WorkflowDispatch::operation).collect(Collectors.toSet());
        assertThat(compWave1Ops).containsExactlyInAnyOrder(
                SharedSellableProductStepDescriptors.OP_REVERT_VARIANT_PRICES,
                SharedSellableProductStepDescriptors.OP_DISCONTINUE_INVENTORY_ITEMS
        );

        WorkflowDispatch revertPriceDispatch = findByOp(compWave1, SharedSellableProductStepDescriptors.OP_REVERT_VARIANT_PRICES);
        RevertVariantPricesUndo revertUndo = (RevertVariantPricesUndo) revertPriceDispatch.input();
        assertThat(revertUndo.entries()).containsExactly(compEntry);
        succeed(executionId, revertPriceDispatch, WorkflowUnit.INSTANCE);

        WorkflowDispatch discontinueDispatch = findByOp(compWave1, SharedSellableProductStepDescriptors.OP_DISCONTINUE_INVENTORY_ITEMS);
        DiscontinueInventoryUndo discontinueUndo = (DiscontinueInventoryUndo) discontinueDispatch.input();
        assertThat(discontinueUndo.inventoryItemIds()).containsExactly("inv-200");
        succeed(executionId, discontinueDispatch, WorkflowUnit.INSTANCE);

        List<WorkflowDispatch> compWave2 = newDispatches(cursor);
        assertThat(compWave2).hasSize(1);
        WorkflowDispatch restoreDispatch = compWave2.getFirst();
        assertThat(restoreDispatch.operation()).isEqualTo(UpdateProductVariantStepDescriptors.OP_RESTORE_VARIANT);
        RestoreVariantUndo restoreUndo = (RestoreVariantUndo) restoreDispatch.input();
        assertThat(restoreUndo.expectedCurrentSku()).isEqualTo("SKU-1-NEW");
        assertThat(restoreUndo.previousSku()).isEqualTo("SKU-1-OLD");
        assertThat(restoreUndo.previousManageInventory()).isFalse();
        succeed(executionId, restoreDispatch, WorkflowUnit.INSTANCE);

        WorkflowExecutionState finalState = loadState(executionId);
        assertThat(finalState.status()).isEqualTo(ExecutionStatus.COMPENSATED);
    }

    @Test
    void validateStart_rejectsInvalidPriceAndInventoryLines() {
        UpdateProductVariantInput badPriceRange = new UpdateProductVariantInput(
                MERCHANT_ID,
                ACTOR_ID,
                "prod-100",
                "var-100",
                null,
                null,
                "SKU-1",
                null,
                true,
                new UpdateProductVariantInput.PriceInput(
                        "Retail",
                        "USD",
                        BigDecimal.TEN,
                        5,
                        2,
                        List.of(new PriceRuleInput("region", "US", "EQ", 1))
                ),
                List.of(),
                List.of(),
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
                null,
                null,
                "SKU-1",
                null,
                true,
                null,
                List.of(new InventorySyncLineInput(
                        "SKU-1",
                        "loc-1",
                        null,
                        "UNKNOWN_OP",
                        null,
                        null
                )),
                List.of(),
                List.of()
        );
        assertThatThrownBy(() -> provider.validateStart(MERCHANT_ID, unsupportedOp))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unsupported inventory line op");

        UpdateProductVariantInput duplicateAdjust = new UpdateProductVariantInput(
                MERCHANT_ID,
                ACTOR_ID,
                "prod-100",
                "var-100",
                null,
                null,
                "SKU-1",
                null,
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
                ),
                List.of(),
                List.of()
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

    private void failNonRetryable(String executionId, WorkflowDispatch dispatch, String reason) {
        WorkflowSignal signal = new WorkflowSignal(
                UUID.randomUUID().toString(),
                executionId,
                dispatch.nodeId(),
                dispatch.logicalOperationId(),
                dispatch.attemptId(),
                dispatch.attempt(),
                dispatch.phase(),
                WorkflowSignalOutcome.FAILED,
                null,
                WorkflowFailureClassification.NON_RETRYABLE,
                "ERR_STEP_FAILED",
                reason,
                dispatch.payloadVersion(),
                NOW
        );
        harness.runtime().accept(MERCHANT_ID, signal, NOW);
    }
}
