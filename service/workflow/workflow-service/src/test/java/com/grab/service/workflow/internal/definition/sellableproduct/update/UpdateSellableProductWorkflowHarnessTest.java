package com.grab.service.workflow.internal.definition.sellableproduct.update;

import com.grab.service.contract.event.workflow.sellableproduct.create.ApplyStatusStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateInventoryItemsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateInventoryItemsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.create.DiscontinueInventoryUndo;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AdjustInventoryItemsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AdjustInventoryItemsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AssertPublicationTargetsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AssertStockPathsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.DescriptionInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.InventorySyncLineInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.MediaInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PricePair;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PublicationLineInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PublishTargetsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PublishedTarget;
import com.grab.service.contract.event.workflow.sellableproduct.shared.RepublishTargetsUndo;
import com.grab.service.contract.event.workflow.sellableproduct.shared.ResolvedVariant;
import com.grab.service.contract.event.workflow.sellableproduct.shared.RevertVariantPricesUndo;
import com.grab.service.contract.event.workflow.sellableproduct.shared.SharedSellableProductStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UnpublishTargetsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UnpublishTargetsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UnpublishTargetsUndo;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UpsertVariantPricesStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UpsertVariantPricesStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.update.AssertProductUpdatableStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.update.AssertProductUpdatableStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.update.FinalizeRemovedVariantsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.update.ProductBeforeSnapshotPayload;
import com.grab.service.contract.event.workflow.sellableproduct.update.RestoreProductSnapshotUndo;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateProductStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateProductStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateSellableProductInput;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateSellableProductResult;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateSellableProductStepDescriptors;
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

class UpdateSellableProductWorkflowHarnessTest {

    private static final String MERCHANT_ID = "merchant-1";
    private static final String ACTOR_ID = "actor-1";
    private static final Instant NOW = Instant.parse("2026-12-08T00:00:00Z");

    private WorkflowTestHarness harness;
    private UpdateSellableProductWorkflowProvider provider;

    @BeforeEach
    void setUp() {
        harness = new WorkflowTestHarness();
        provider = new UpdateSellableProductWorkflowProvider();
        harness.registry().register(provider);
    }

    @Test
    void executesFullUpdateWorkflowWithFinalizeRemovedVariantsAndAdjustPivot() {
        String executionId = "exec-update-1";
        UpdateSellableProductInput input = fullUpdateInput();

        RuntimeStartResult started = startWorkflow(executionId, "idem-update-1", input);
        assertThat(started.execution().state().status()).isEqualTo(ExecutionStatus.RUNNING);

        int cursor = advanceThroughWave5(executionId, 0, true);

        List<WorkflowDispatch> wave6 = newDispatches(cursor);
        cursor += wave6.size();
        assertThat(wave6).hasSize(1);
        WorkflowDispatch adjustDispatch = wave6.getFirst();
        assertThat(adjustDispatch.operation()).isEqualTo(SharedSellableProductStepDescriptors.OP_ADJUST_INVENTORY_ITEMS);
        AdjustInventoryItemsStepRequest adjustReq = (AdjustInventoryItemsStepRequest) adjustDispatch.input();
        assertThat(adjustReq.lines())
                .singleElement()
                .satisfies(line -> {
                    assertThat(line.inventoryItemId()).isEqualTo("inv-adjusted-1");
                    assertThat(line.newOnHandQuantity()).isEqualTo(42);
                });
        succeed(executionId, adjustDispatch, new AdjustInventoryItemsStepResult(List.of("inv-adjusted-1")));

        List<WorkflowDispatch> wave7 = newDispatches(cursor);
        assertThat(wave7).hasSize(1);
        WorkflowDispatch finalizeDispatch = wave7.getFirst();
        assertThat(finalizeDispatch.operation()).isEqualTo(UpdateSellableProductStepDescriptors.OP_FINALIZE_REMOVED_VARIANTS);
        FinalizeRemovedVariantsStepRequest finalizeReq = (FinalizeRemovedVariantsStepRequest) finalizeDispatch.input();
        assertThat(finalizeReq.variantIds()).containsExactly("var-dropped");
        succeed(executionId, finalizeDispatch, WorkflowUnit.INSTANCE);

        WorkflowExecutionState finalState = loadState(executionId);
        assertThat(finalState.status()).isEqualTo(ExecutionStatus.COMPLETED);
        UpdateSellableProductResult result = (UpdateSellableProductResult) finalState.result();
        assertThat(result.productId()).isEqualTo("prod-100");
        assertThat(result.pricePairs()).containsExactly(
                new PricePair("var-100", "SKU-1", "ps-100")
        );
        assertThat(result.inventoryItemIds()).containsExactly("inv-created-1", "inv-adjusted-1");
        assertThat(result.publishedTargets()).containsExactly(
                new PublishedTarget("var-100", "sc-1")
        );
    }

    @Test
    void skipsWave0bStockPathsWhenPublishedVariantsAreUnmanagedAndUsesOverrideFiltersForMixedVariants() {
        String unmanagedExec = "exec-update-unmanaged";
        UpdateSellableProductInput unmanagedInput = new UpdateSellableProductInput(
                MERCHANT_ID,
                ACTOR_ID,
                "prod-100",
                null,
                new UpdateSellableProductInput.ProductInput(
                        "Service Item",
                        "cat-1",
                        "NEW",
                        null,
                        "service-item",
                        "ACTIVE",
                        new UpdateSellableProductInput.VariantSyncInput("LEAVE_AS_IS", List.of(), List.of())
                ),
                List.of(),
                List.of(),
                List.of(new PublicationLineInput("SKU-UNMANAGED", "sc-1")),
                List.of(),
                null,
                null
        );
        startWorkflow(unmanagedExec, "idem-unmanaged", unmanagedInput);

        int unmanagedCursor = 0;
        List<WorkflowDispatch> wave0a = newDispatches(unmanagedCursor);
        unmanagedCursor += wave0a.size();
        succeed(
                unmanagedExec,
                findByOp(wave0a, UpdateSellableProductStepDescriptors.OP_ASSERT_PRODUCT_UPDATABLE),
                new AssertProductUpdatableStepResult(
                        "prod-100",
                        "ACTIVE",
                        List.of(new AssertProductUpdatableStepResult.VariantTrackingInfo("var-1", "SKU-UNMANAGED", false))
                )
        );
        succeed(
                unmanagedExec,
                findByOp(wave0a, SharedSellableProductStepDescriptors.OP_ASSERT_PUBLICATION_TARGETS),
                WorkflowUnit.INSTANCE
        );

        List<WorkflowDispatch> afterWave0a = newDispatches(unmanagedCursor);
        unmanagedCursor += afterWave0a.size();
        assertThat(afterWave0a).hasSize(1);
        assertThat(afterWave0a.getFirst().operation()).isEqualTo(UpdateSellableProductStepDescriptors.OP_UPDATE_PRODUCT);
        succeed(unmanagedExec, afterWave0a.getFirst(), new UpdateProductStepResult(
                "prod-100",
                "ACTIVE",
                List.of(new ResolvedVariant("var-1", "SKU-UNMANAGED"))
        ));

        List<WorkflowDispatch> assertPub = newDispatches(unmanagedCursor);
        unmanagedCursor += assertPub.size();
        assertThat(assertPub.getFirst().operation()).isEqualTo(SharedSellableProductStepDescriptors.OP_ASSERT_PRODUCT_PUBLISHABLE);
        succeed(unmanagedExec, assertPub.getFirst(), WorkflowUnit.INSTANCE);

        List<WorkflowDispatch> publishWave = newDispatches(unmanagedCursor);
        unmanagedCursor += publishWave.size();
        assertThat(publishWave.getFirst().operation()).isEqualTo(SharedSellableProductStepDescriptors.OP_PUBLISH_TARGETS);
        succeed(unmanagedExec, publishWave.getFirst(), new PublishTargetsStepResult(
                List.of(new PublishedTarget("var-1", "sc-1"))
        ));
        assertThat(loadState(unmanagedExec).status()).isEqualTo(ExecutionStatus.COMPLETED);

        String mixedExec = "exec-update-mixed";
        UpdateSellableProductInput mixedInput = new UpdateSellableProductInput(
                MERCHANT_ID,
                ACTOR_ID,
                "prod-200",
                null,
                new UpdateSellableProductInput.ProductInput(
                        "Mixed Variant Product",
                        "cat-1",
                        "NEW",
                        null,
                        "mixed-variant-product",
                        "ACTIVE",
                        new UpdateSellableProductInput.VariantSyncInput(
                                "FULL_SYNC",
                                List.of(
                                        new UpdateSellableProductInput.VariantOverrideInput(
                                                "SKU-TRACKED",
                                                null,
                                                "k1",
                                                List.of(),
                                                true
                                        ),
                                        new UpdateSellableProductInput.VariantOverrideInput(
                                                "SKU-DISABLED",
                                                null,
                                                "k2",
                                                List.of(),
                                                false
                                        )
                                ),
                                List.of()
                        )
                ),
                List.of(),
                List.of(),
                List.of(
                        new PublicationLineInput("SKU-TRACKED", "sc-1"),
                        new PublicationLineInput("SKU-DISABLED", "sc-1")
                ),
                List.of(),
                null,
                null
        );
        startWorkflow(mixedExec, "idem-mixed", mixedInput);

        List<WorkflowDispatch> mixedWave0a = newDispatches(unmanagedCursor);
        unmanagedCursor += mixedWave0a.size();
        succeed(
                mixedExec,
                findByOp(mixedWave0a, UpdateSellableProductStepDescriptors.OP_ASSERT_PRODUCT_UPDATABLE),
                new AssertProductUpdatableStepResult(
                        "prod-200",
                        "ACTIVE",
                        List.of(new AssertProductUpdatableStepResult.VariantTrackingInfo("var-2", "SKU-DISABLED", true))
                )
        );
        succeed(
                mixedExec,
                findByOp(mixedWave0a, SharedSellableProductStepDescriptors.OP_ASSERT_PUBLICATION_TARGETS),
                WorkflowUnit.INSTANCE
        );

        List<WorkflowDispatch> mixedWave0b = newDispatches(unmanagedCursor);
        assertThat(mixedWave0b).hasSize(1);
        WorkflowDispatch mixedStockDispatch = mixedWave0b.getFirst();
        assertThat(mixedStockDispatch.operation()).isEqualTo(SharedSellableProductStepDescriptors.OP_ASSERT_STOCK_PATHS);
        AssertStockPathsStepRequest mixedStockReq = (AssertStockPathsStepRequest) mixedStockDispatch.input();
        assertThat(mixedStockReq.trackedSkus()).containsExactly("SKU-TRACKED");
    }

    @Test
    void failsFastInWave0WithoutMutatingWhenChannelAssertionFails() {
        String executionId = "exec-update-fail-w0";
        UpdateSellableProductInput input = new UpdateSellableProductInput(
                MERCHANT_ID,
                ACTOR_ID,
                "prod-100",
                null,
                new UpdateSellableProductInput.ProductInput(
                        "Classic Tee Updated",
                        "cat-1",
                        "NEW",
                        null,
                        "classic-tee",
                        "ACTIVE",
                        new UpdateSellableProductInput.VariantSyncInput("LEAVE_AS_IS", List.of(), List.of())
                ),
                List.of(),
                List.of(),
                List.of(new PublicationLineInput("SKU-1", "sc-invalid")),
                List.of(),
                null,
                null
        );
        startWorkflow(executionId, "idem-update-fail-w0", input);

        List<WorkflowDispatch> wave0a = newDispatches(0);
        assertThat(wave0a).hasSize(2);
        succeed(
                executionId,
                findByOp(wave0a, UpdateSellableProductStepDescriptors.OP_ASSERT_PRODUCT_UPDATABLE),
                new AssertProductUpdatableStepResult(
                        "prod-100",
                        "DRAFT",
                        List.of(new AssertProductUpdatableStepResult.VariantTrackingInfo("var-100", "SKU-1", true))
                )
        );
        failNonRetryable(
                executionId,
                findByOp(wave0a, SharedSellableProductStepDescriptors.OP_ASSERT_PUBLICATION_TARGETS),
                "Sales channel not usable"
        );

        WorkflowExecutionState finalState = loadState(executionId);
        assertThat(finalState.status()).isEqualTo(ExecutionStatus.COMPENSATED);
        assertThat(harness.infrastructure().publishedDispatches()).hasSize(2);
    }

    @Test
    void compensatesUpsertPricingAndUpdateProductWhenCreateInventoryFailsInWave2() {
        String executionId = "exec-update-fail-w2";
        startWorkflow(executionId, "idem-update-fail-w2", fullUpdateInput());

        int cursor = advanceThroughWave1(executionId, 0);

        List<WorkflowDispatch> wave2 = newDispatches(cursor);
        cursor += wave2.size();
        succeed(executionId, findByOp(wave2, SharedSellableProductStepDescriptors.OP_REPLACE_MEDIA), WorkflowUnit.INSTANCE);
        List<WorkflowDispatch> afterMedia = newDispatches(cursor);
        cursor += afterMedia.size();
        succeed(executionId, afterMedia.getFirst(), WorkflowUnit.INSTANCE);

        UpsertVariantPricesStepResult.PriceCompensationEntry compEntry = priceCompEntry();
        succeed(
                executionId,
                findByOp(wave2, SharedSellableProductStepDescriptors.OP_UPSERT_VARIANT_PRICES),
                new UpsertVariantPricesStepResult(
                        List.of(new PricePair("var-100", "SKU-1", "ps-100")),
                        List.of(compEntry)
                )
        );
        failNonRetryable(
                executionId,
                findByOp(wave2, SharedSellableProductStepDescriptors.OP_CREATE_INVENTORY_ITEMS),
                "Inventory already exists"
        );

        List<WorkflowDispatch> compWave1 = newDispatches(cursor);
        cursor += compWave1.size();
        assertThat(compWave1).hasSize(1);
        assertThat(compWave1.getFirst().operation()).isEqualTo(SharedSellableProductStepDescriptors.OP_REVERT_VARIANT_PRICES);
        succeed(executionId, compWave1.getFirst(), WorkflowUnit.INSTANCE);

        List<WorkflowDispatch> compWave2 = newDispatches(cursor);
        assertThat(compWave2).hasSize(1);
        assertThat(compWave2.getFirst().operation()).isEqualTo(UpdateSellableProductStepDescriptors.OP_RESTORE_PRODUCT_SNAPSHOT);
        succeed(executionId, compWave2.getFirst(), WorkflowUnit.INSTANCE);

        WorkflowExecutionState finalState = loadState(executionId);
        assertThat(finalState.status()).isEqualTo(ExecutionStatus.COMPENSATED);
    }

    @Test
    void compensatesStatusWave2AndWave1WhenAssertProductPublishableFailsInWave4() {
        String executionId = "exec-update-fail-w4";
        startWorkflow(executionId, "idem-update-fail-w4", fullUpdateInput());

        int cursor = advanceThroughWave3(executionId, 0);

        List<WorkflowDispatch> wave4 = newDispatches(cursor);
        cursor += wave4.size();
        assertThat(wave4).hasSize(1);
        failNonRetryable(
                executionId,
                findByOp(wave4, SharedSellableProductStepDescriptors.OP_ASSERT_PRODUCT_PUBLISHABLE),
                "Product missing required content"
        );

        List<WorkflowDispatch> compWave1 = newDispatches(cursor);
        cursor += compWave1.size();
        Set<String> compWave1Ops = compWave1.stream().map(WorkflowDispatch::operation).collect(Collectors.toSet());
        assertThat(compWave1Ops).containsExactlyInAnyOrder(
                SharedSellableProductStepDescriptors.OP_REVERT_VARIANT_PRICES,
                SharedSellableProductStepDescriptors.OP_DISCONTINUE_INVENTORY_ITEMS
        );
        for (WorkflowDispatch dispatch : compWave1) {
            succeed(executionId, dispatch, WorkflowUnit.INSTANCE);
        }

        List<WorkflowDispatch> compWave2 = newDispatches(cursor);
        assertThat(compWave2).hasSize(1);
        WorkflowDispatch restoreDispatch = compWave2.getFirst();
        assertThat(restoreDispatch.operation()).isEqualTo(UpdateSellableProductStepDescriptors.OP_RESTORE_PRODUCT_SNAPSHOT);
        RestoreProductSnapshotUndo undo = (RestoreProductSnapshotUndo) restoreDispatch.input();
        assertThat(undo.snapshot().status()).isEqualTo("DRAFT");
        succeed(executionId, restoreDispatch, WorkflowUnit.INSTANCE);

        WorkflowExecutionState finalState = loadState(executionId);
        assertThat(finalState.status()).isEqualTo(ExecutionStatus.COMPENSATED);
    }

    @Test
    void compensatesPublishTargetsWhenUnpublishTargetsFailsInWave5() {
        String executionId = "exec-update-fail-w5";
        startWorkflow(executionId, "idem-update-fail-w5", fullUpdateInput());

        int cursor = advanceThroughWave4(executionId, 0);

        List<WorkflowDispatch> wave5a = newDispatches(cursor);
        cursor += wave5a.size();
        assertThat(wave5a).hasSize(1);
        assertThat(wave5a.getFirst().operation()).isEqualTo(SharedSellableProductStepDescriptors.OP_PUBLISH_TARGETS);
        succeed(executionId, wave5a.getFirst(), new PublishTargetsStepResult(
                List.of(new PublishedTarget("var-100", "sc-1")),
                List.of(new PublishedTarget("var-100", "sc-1"))
        ));

        List<WorkflowDispatch> wave5b = newDispatches(cursor);
        cursor += wave5b.size();
        assertThat(wave5b).hasSize(1);
        assertThat(wave5b.getFirst().operation()).isEqualTo(UpdateSellableProductStepDescriptors.OP_UNPUBLISH_TARGETS_FORWARD);
        failNonRetryable(executionId, wave5b.getFirst(), "Unpublish failed");

        List<WorkflowDispatch> compWave1 = newDispatches(cursor);
        cursor += compWave1.size();
        assertThat(compWave1).hasSize(1);
        WorkflowDispatch undoPub = compWave1.getFirst();
        assertThat(undoPub.operation()).isEqualTo(SharedSellableProductStepDescriptors.OP_UNPUBLISH_TARGETS);
        UnpublishTargetsUndo undoPubPayload = (UnpublishTargetsUndo) undoPub.input();
        assertThat(undoPubPayload.targets()).containsExactly(new PublishedTarget("var-100", "sc-1"));
        succeed(executionId, undoPub, WorkflowUnit.INSTANCE);

        List<WorkflowDispatch> compWave2 = newDispatches(cursor);
        cursor += compWave2.size();
        Set<String> compWave2Ops = compWave2.stream().map(WorkflowDispatch::operation).collect(Collectors.toSet());
        assertThat(compWave2Ops).containsExactlyInAnyOrder(
                SharedSellableProductStepDescriptors.OP_REVERT_VARIANT_PRICES,
                SharedSellableProductStepDescriptors.OP_DISCONTINUE_INVENTORY_ITEMS
        );
        for (WorkflowDispatch dispatch : compWave2) {
            succeed(executionId, dispatch, WorkflowUnit.INSTANCE);
        }

        List<WorkflowDispatch> compWave3 = newDispatches(cursor);
        assertThat(compWave3).hasSize(1);
        assertThat(compWave3.getFirst().operation()).isEqualTo(UpdateSellableProductStepDescriptors.OP_RESTORE_PRODUCT_SNAPSHOT);
        succeed(executionId, compWave3.getFirst(), WorkflowUnit.INSTANCE);

        WorkflowExecutionState finalState = loadState(executionId);
        assertThat(finalState.status()).isEqualTo(ExecutionStatus.COMPENSATED);
    }

    @Test
    void compensatesWaves5Through1InReverseOrderWhenAdjustInventoryPivotFailsInWave6() {
        String executionId = "exec-update-fail-w6";
        startWorkflow(executionId, "idem-update-fail-w6", fullUpdateInput());

        int cursor = advanceThroughWave5(executionId, 0, true);

        List<WorkflowDispatch> wave6 = newDispatches(cursor);
        cursor += wave6.size();
        assertThat(wave6).hasSize(1);
        WorkflowDispatch adjustDispatch = wave6.getFirst();
        assertThat(adjustDispatch.operation()).isEqualTo(SharedSellableProductStepDescriptors.OP_ADJUST_INVENTORY_ITEMS);
        failNonRetryable(executionId, adjustDispatch, "Negative on hand");

        List<WorkflowDispatch> compWave1 = newDispatches(cursor);
        cursor += compWave1.size();
        assertThat(compWave1).hasSize(1);
        WorkflowDispatch republishDispatch = compWave1.getFirst();
        assertThat(republishDispatch.operation()).isEqualTo(UpdateSellableProductStepDescriptors.OP_REPUBLISH_TARGETS);
        RepublishTargetsUndo republishUndo = (RepublishTargetsUndo) republishDispatch.input();
        assertThat(republishUndo.targets()).containsExactly(new PublishedTarget("var-100", "sc-old"));
        succeed(executionId, republishDispatch, WorkflowUnit.INSTANCE);

        List<WorkflowDispatch> compWave2 = newDispatches(cursor);
        cursor += compWave2.size();
        assertThat(compWave2).hasSize(1);
        WorkflowDispatch unpublishUndoDispatch = compWave2.getFirst();
        assertThat(unpublishUndoDispatch.operation()).isEqualTo(SharedSellableProductStepDescriptors.OP_UNPUBLISH_TARGETS);
        succeed(executionId, unpublishUndoDispatch, WorkflowUnit.INSTANCE);

        List<WorkflowDispatch> compWave3 = newDispatches(cursor);
        cursor += compWave3.size();
        Set<String> compWave3Ops = compWave3.stream().map(WorkflowDispatch::operation).collect(Collectors.toSet());
        assertThat(compWave3Ops).containsExactlyInAnyOrder(
                SharedSellableProductStepDescriptors.OP_REVERT_VARIANT_PRICES,
                SharedSellableProductStepDescriptors.OP_DISCONTINUE_INVENTORY_ITEMS
        );
        WorkflowDispatch discontinueDispatch = findByOp(compWave3, SharedSellableProductStepDescriptors.OP_DISCONTINUE_INVENTORY_ITEMS);
        DiscontinueInventoryUndo discontinueUndo = (DiscontinueInventoryUndo) discontinueDispatch.input();
        assertThat(discontinueUndo.inventoryItemIds()).containsExactly("inv-created-1");
        WorkflowDispatch revertPriceDispatch = findByOp(compWave3, SharedSellableProductStepDescriptors.OP_REVERT_VARIANT_PRICES);
        RevertVariantPricesUndo revertUndo = (RevertVariantPricesUndo) revertPriceDispatch.input();
        assertThat(revertUndo.entries()).containsExactly(priceCompEntry());
        succeed(executionId, discontinueDispatch, WorkflowUnit.INSTANCE);
        succeed(executionId, revertPriceDispatch, WorkflowUnit.INSTANCE);

        List<WorkflowDispatch> compWave4 = newDispatches(cursor);
        assertThat(compWave4).hasSize(1);
        WorkflowDispatch restoreDispatch = compWave4.getFirst();
        assertThat(restoreDispatch.operation()).isEqualTo(UpdateSellableProductStepDescriptors.OP_RESTORE_PRODUCT_SNAPSHOT);
        RestoreProductSnapshotUndo restoreUndo = (RestoreProductSnapshotUndo) restoreDispatch.input();
        assertThat(restoreUndo.expectedCurrentName()).isEqualTo("Classic Tee Updated");
        assertThat(restoreUndo.snapshot().name()).isEqualTo("Classic Tee");
        assertThat(restoreUndo.snapshot().status()).isEqualTo("DRAFT");
        succeed(executionId, restoreDispatch, WorkflowUnit.INSTANCE);

        WorkflowExecutionState finalState = loadState(executionId);
        assertThat(finalState.status()).isEqualTo(ExecutionStatus.COMPENSATED);
    }

    @Test
    void validateStart_rejectsInvalidFieldsAndDuplicates() {
        UpdateSellableProductInput.ProductInput validProduct = new UpdateSellableProductInput.ProductInput(
                "Classic Tee",
                "cat-1",
                "NEW",
                null,
                "classic-tee",
                "ACTIVE",
                new UpdateSellableProductInput.VariantSyncInput("LEAVE_AS_IS", List.of(), List.of())
        );

        UpdateSellableProductInput badIntent = new UpdateSellableProductInput(
                MERCHANT_ID,
                ACTOR_ID,
                "prod-100",
                null,
                new UpdateSellableProductInput.ProductInput(
                        "Classic Tee",
                        "cat-1",
                        "NEW",
                        null,
                        "classic-tee",
                        "ACTIVE",
                        new UpdateSellableProductInput.VariantSyncInput("INVALID_INTENT", List.of(), List.of())
                ),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                null,
                null
        );
        assertThatThrownBy(() -> provider.validateStart(MERCHANT_ID, badIntent))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unsupported variantSync.intent");

        UpdateSellableProductInput duplicatePub = new UpdateSellableProductInput(
                MERCHANT_ID,
                ACTOR_ID,
                "prod-100",
                null,
                validProduct,
                List.of(),
                List.of(),
                List.of(
                        new PublicationLineInput("SKU-1", "sc-1"),
                        new PublicationLineInput("SKU-1", "sc-1")
                ),
                List.of(),
                null,
                null
        );
        assertThatThrownBy(() -> provider.validateStart(MERCHANT_ID, duplicatePub))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Duplicate publication line");

        UpdateSellableProductInput badQuantityRange = new UpdateSellableProductInput(
                MERCHANT_ID,
                ACTOR_ID,
                "prod-100",
                null,
                validProduct,
                List.of(new UpdateSellableProductInput.PricingLineInput(
                        "SKU-1",
                        null,
                        "Base",
                        "USD",
                        BigDecimal.TEN,
                        10,
                        2,
                        List.of()
                )),
                List.of(),
                List.of(),
                List.of(),
                null,
                null
        );
        assertThatThrownBy(() -> provider.validateStart(MERCHANT_ID, badQuantityRange))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("minQuantity must not exceed maxQuantity");

        UpdateSellableProductInput blankMediaKey = new UpdateSellableProductInput(
                MERCHANT_ID,
                ACTOR_ID,
                "prod-100",
                null,
                validProduct,
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(new MediaInput(null, " ", "image/jpeg", 0)),
                null
        );
        assertThatThrownBy(() -> provider.validateStart(MERCHANT_ID, blankMediaKey))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("medias[].storageKey");
    }

    @Test
    void unpublishLines_referencingSkuRemovedInWave1_resolvesVariantIdFromPreUpdateSnapshot() {
        UpdateSellableProductInput input = new UpdateSellableProductInput(
                MERCHANT_ID,
                ACTOR_ID,
                "prod-100",
                null,
                new UpdateSellableProductInput.ProductInput(
                        "Classic Tee Updated",
                        "cat-1",
                        "NEW",
                        null,
                        "classic-tee",
                        "DRAFT",
                        new UpdateSellableProductInput.VariantSyncInput("COLLAPSE_TO_STANDALONE", List.of(), List.of())
                ),
                List.of(),
                List.of(),
                List.of(),
                List.of(new PublicationLineInput("SKU-DROPPED", "sc-old")),
                null,
                null
        );

        String executionId = "exec-unpublish-dropped";
        RuntimeStartResult started = startWorkflow(executionId, "idem-unpublish-dropped", input);
        assertThat(started.execution().state().status()).isEqualTo(ExecutionStatus.RUNNING);

        int cursor = 0;
        List<WorkflowDispatch> wave0 = newDispatches(cursor);
        cursor += wave0.size();
        succeed(
                executionId,
                findByOp(wave0, UpdateSellableProductStepDescriptors.OP_ASSERT_PRODUCT_UPDATABLE),
                new AssertProductUpdatableStepResult(
                        "prod-100",
                        "DRAFT",
                        List.of(
                                new AssertProductUpdatableStepResult.VariantTrackingInfo("var-keep", "SKU-KEEP", false),
                                new AssertProductUpdatableStepResult.VariantTrackingInfo("var-dropped", "SKU-DROPPED", false)
                        )
                )
        );
        succeed(
                executionId,
                findByOp(wave0, SharedSellableProductStepDescriptors.OP_ASSERT_PUBLICATION_TARGETS),
                WorkflowUnit.INSTANCE
        );

        List<WorkflowDispatch> wave1 = newDispatches(cursor);
        cursor += wave1.size();
        WorkflowDispatch updateDispatch = findByOp(wave1, UpdateSellableProductStepDescriptors.OP_UPDATE_PRODUCT);
        succeed(
                executionId,
                updateDispatch,
                new UpdateProductStepResult(
                        "prod-100",
                        "DRAFT",
                        List.of(new ResolvedVariant("var-keep", "SKU-KEEP")),
                        "Classic Tee Updated",
                        "cat-1",
                        "classic-tee",
                        beforeSnapshot(),
                        List.of("var-dropped")
                )
        );

        List<WorkflowDispatch> wave5 = newDispatches(cursor);
        cursor += wave5.size();
        WorkflowDispatch unpublishDispatch = findByOp(wave5, UpdateSellableProductStepDescriptors.OP_UNPUBLISH_TARGETS_FORWARD);
        UnpublishTargetsStepRequest unpublishReq = (UnpublishTargetsStepRequest) unpublishDispatch.input();
        assertThat(unpublishReq.targets()).containsExactly(new PublishedTarget("var-dropped", "sc-old"));
        succeed(
                executionId,
                unpublishDispatch,
                new UnpublishTargetsStepResult(List.of(new PublishedTarget("var-dropped", "sc-old")))
        );

        List<WorkflowDispatch> wave6 = newDispatches(cursor);
        cursor += wave6.size();
        WorkflowDispatch finalizeDispatch = findByOp(wave6, UpdateSellableProductStepDescriptors.OP_FINALIZE_REMOVED_VARIANTS);
        succeed(executionId, finalizeDispatch, WorkflowUnit.INSTANCE);

        assertThat(loadState(executionId).status()).isEqualTo(ExecutionStatus.COMPLETED);
    }

    private RuntimeStartResult startWorkflow(String executionId, String idempotencyKey, UpdateSellableProductInput input) {
        StartWorkflowCommand startCommand = new StartWorkflowCommand(
                UpdateSellableProductStepDescriptors.WORKFLOW_NAME,
                UpdateSellableProductStepDescriptors.WORKFLOW_VERSION,
                UpdateSellableProductStepDescriptors.PAYLOAD_VERSION,
                MERCHANT_ID,
                idempotencyKey,
                input,
                executionId
        );
        return harness.runtime().start(startCommand, NOW);
    }

    private int advanceThroughWave1(String executionId, int initialCursor) {
        int cursor = initialCursor;
        List<WorkflowDispatch> wave0a = newDispatches(cursor);
        cursor += wave0a.size();
        Set<String> wave0aOps = wave0a.stream().map(WorkflowDispatch::operation).collect(Collectors.toSet());
        assertThat(wave0aOps).containsExactlyInAnyOrder(
                UpdateSellableProductStepDescriptors.OP_ASSERT_PRODUCT_UPDATABLE,
                SharedSellableProductStepDescriptors.OP_ASSERT_PUBLICATION_TARGETS
        );
        WorkflowDispatch assertProductDispatch = findByOp(wave0a, UpdateSellableProductStepDescriptors.OP_ASSERT_PRODUCT_UPDATABLE);
        AssertProductUpdatableStepRequest assertProductReq = (AssertProductUpdatableStepRequest) assertProductDispatch.input();
        assertThat(assertProductReq.productId()).isEqualTo("prod-100");
        assertThat(assertProductReq.targetStatus()).isEqualTo("ACTIVE");
        succeed(executionId, assertProductDispatch, new AssertProductUpdatableStepResult(
                "prod-100",
                "DRAFT",
                List.of(new AssertProductUpdatableStepResult.VariantTrackingInfo("var-100", "SKU-1", true))
        ));

        WorkflowDispatch assertChannelsDispatch = findByOp(wave0a, SharedSellableProductStepDescriptors.OP_ASSERT_PUBLICATION_TARGETS);
        AssertPublicationTargetsStepRequest assertChannelsReq = (AssertPublicationTargetsStepRequest) assertChannelsDispatch.input();
        assertThat(assertChannelsReq.salesChannelIds()).containsExactly("sc-1");
        assertThat(assertChannelsReq.unpublishChannelIds()).containsExactly("sc-old");
        succeed(executionId, assertChannelsDispatch, WorkflowUnit.INSTANCE);

        List<WorkflowDispatch> wave0b = newDispatches(cursor);
        cursor += wave0b.size();
        assertThat(wave0b).hasSize(1);
        WorkflowDispatch stockPathDispatch = wave0b.getFirst();
        assertThat(stockPathDispatch.operation()).isEqualTo(SharedSellableProductStepDescriptors.OP_ASSERT_STOCK_PATHS);
        AssertStockPathsStepRequest stockReq = (AssertStockPathsStepRequest) stockPathDispatch.input();
        assertThat(stockReq.salesChannelIds()).containsExactly("sc-1");
        assertThat(stockReq.trackedSkus()).containsExactly("SKU-1");
        succeed(executionId, stockPathDispatch, WorkflowUnit.INSTANCE);

        List<WorkflowDispatch> wave1 = newDispatches(cursor);
        cursor += wave1.size();
        assertThat(wave1).hasSize(1);
        WorkflowDispatch updateProductDispatch = wave1.getFirst();
        assertThat(updateProductDispatch.operation()).isEqualTo(UpdateSellableProductStepDescriptors.OP_UPDATE_PRODUCT);
        UpdateProductStepRequest updateReq = (UpdateProductStepRequest) updateProductDispatch.input();
        assertThat(updateReq.productId()).isEqualTo("prod-100");
        succeed(executionId, updateProductDispatch, new UpdateProductStepResult(
                "prod-100",
                "DRAFT",
                List.of(new ResolvedVariant("var-100", "SKU-1")),
                "Classic Tee Updated",
                "cat-1",
                "classic-tee",
                beforeSnapshot(),
                List.of("var-dropped")
        ));
        return cursor;
    }

    private int advanceThroughWave3(String executionId, int initialCursor) {
        int cursor = advanceThroughWave1(executionId, initialCursor);
        List<WorkflowDispatch> wave2 = newDispatches(cursor);
        cursor += wave2.size();
        Set<String> wave2Ops = wave2.stream().map(WorkflowDispatch::operation).collect(Collectors.toSet());
        assertThat(wave2Ops).containsExactlyInAnyOrder(
                SharedSellableProductStepDescriptors.OP_REPLACE_MEDIA,
                SharedSellableProductStepDescriptors.OP_UPSERT_VARIANT_PRICES,
                SharedSellableProductStepDescriptors.OP_CREATE_INVENTORY_ITEMS
        );

        succeed(executionId, findByOp(wave2, SharedSellableProductStepDescriptors.OP_REPLACE_MEDIA), WorkflowUnit.INSTANCE);
        List<WorkflowDispatch> afterMedia = newDispatches(cursor);
        cursor += afterMedia.size();
        assertThat(afterMedia).hasSize(1);
        assertThat(afterMedia.getFirst().operation()).isEqualTo(SharedSellableProductStepDescriptors.OP_REPLACE_DESCRIPTIONS);
        succeed(executionId, afterMedia.getFirst(), WorkflowUnit.INSTANCE);

        WorkflowDispatch pricingDispatch = findByOp(wave2, SharedSellableProductStepDescriptors.OP_UPSERT_VARIANT_PRICES);
        UpsertVariantPricesStepRequest pricingReq = (UpsertVariantPricesStepRequest) pricingDispatch.input();
        assertThat(pricingReq.lines().getFirst().variantId()).isEqualTo("var-100");
        succeed(executionId, pricingDispatch, new UpsertVariantPricesStepResult(
                List.of(new PricePair("var-100", "SKU-1", "ps-100")),
                List.of(priceCompEntry())
        ));

        WorkflowDispatch createInvDispatch = findByOp(wave2, SharedSellableProductStepDescriptors.OP_CREATE_INVENTORY_ITEMS);
        CreateInventoryItemsStepRequest createInvReq = (CreateInventoryItemsStepRequest) createInvDispatch.input();
        assertThat(createInvReq.lines())
                .singleElement()
                .satisfies(line -> assertThat(line.variantId()).isEqualTo("var-100"));
        succeed(executionId, createInvDispatch, new CreateInventoryItemsStepResult(List.of("inv-created-1")));

        List<WorkflowDispatch> wave3 = newDispatches(cursor);
        cursor += wave3.size();
        assertThat(wave3).hasSize(1);
        WorkflowDispatch applyStatusDispatch = wave3.getFirst();
        assertThat(applyStatusDispatch.operation()).isEqualTo(SharedSellableProductStepDescriptors.OP_APPLY_STATUS);
        ApplyStatusStepRequest applyStatusReq = (ApplyStatusStepRequest) applyStatusDispatch.input();
        assertThat(applyStatusReq.status()).isEqualTo("ACTIVE");
        succeed(executionId, applyStatusDispatch, WorkflowUnit.INSTANCE);
        return cursor;
    }

    private int advanceThroughWave4(String executionId, int initialCursor) {
        int cursor = advanceThroughWave3(executionId, initialCursor);
        List<WorkflowDispatch> wave4 = newDispatches(cursor);
        cursor += wave4.size();
        assertThat(wave4).hasSize(1);
        assertThat(wave4.getFirst().operation()).isEqualTo(SharedSellableProductStepDescriptors.OP_ASSERT_PRODUCT_PUBLISHABLE);
        succeed(executionId, wave4.getFirst(), WorkflowUnit.INSTANCE);
        return cursor;
    }

    private int advanceThroughWave5(String executionId, int initialCursor, boolean unpublishSucceeds) {
        int cursor = advanceThroughWave4(executionId, initialCursor);
        List<WorkflowDispatch> wave5a = newDispatches(cursor);
        cursor += wave5a.size();
        assertThat(wave5a).hasSize(1);
        assertThat(wave5a.getFirst().operation()).isEqualTo(SharedSellableProductStepDescriptors.OP_PUBLISH_TARGETS);
        succeed(executionId, wave5a.getFirst(), new PublishTargetsStepResult(
                List.of(new PublishedTarget("var-100", "sc-1")),
                List.of(new PublishedTarget("var-100", "sc-1"))
        ));

        List<WorkflowDispatch> wave5b = newDispatches(cursor);
        cursor += wave5b.size();
        assertThat(wave5b).hasSize(1);
        assertThat(wave5b.getFirst().operation()).isEqualTo(UpdateSellableProductStepDescriptors.OP_UNPUBLISH_TARGETS_FORWARD);
        if (unpublishSucceeds) {
            succeed(executionId, wave5b.getFirst(), new UnpublishTargetsStepResult(
                    List.of(new PublishedTarget("var-100", "sc-old"))
            ));
        }
        return cursor;
    }

    private static UpdateSellableProductInput fullUpdateInput() {
        return new UpdateSellableProductInput(
                MERCHANT_ID,
                ACTOR_ID,
                "prod-100",
                null,
                new UpdateSellableProductInput.ProductInput(
                        "Classic Tee Updated",
                        "cat-1",
                        "NEW",
                        null,
                        "classic-tee",
                        "ACTIVE",
                        new UpdateSellableProductInput.VariantSyncInput("LEAVE_AS_IS", List.of(), List.of())
                ),
                List.of(new UpdateSellableProductInput.PricingLineInput(
                        "SKU-1",
                        null,
                        "Base Price",
                        "USD",
                        new BigDecimal("29.99"),
                        null,
                        null,
                        List.of()
                )),
                List.of(
                        new InventorySyncLineInput(
                                "SKU-1",
                                "loc-1",
                                null,
                                "CREATE",
                                new InventorySyncLineInput.CreateInventoryInput(10, 2, 5, 10, 100),
                                null
                        ),
                        new InventorySyncLineInput(
                                "SKU-1",
                                "loc-2",
                                "inv-adjusted-1",
                                "ADJUST",
                                null,
                                new InventorySyncLineInput.AdjustInventoryInput(42, "CORRECTION")
                        )
                ),
                List.of(new PublicationLineInput("SKU-1", "sc-1")),
                List.of(new PublicationLineInput("SKU-1", "sc-old")),
                List.of(new MediaInput(null, "staged/1.jpg", "image/jpeg", 0)),
                List.of(new DescriptionInput(null, "overview", "Overview", "Updated body"))
        );
    }

    private static ProductBeforeSnapshotPayload beforeSnapshot() {
        return new ProductBeforeSnapshotPayload(
                "Classic Tee",
                "cat-1",
                "NEW",
                null,
                "DRAFT",
                "classic-tee-old",
                List.of(),
                List.of(),
                List.of()
        );
    }

    private static UpsertVariantPricesStepResult.PriceCompensationEntry priceCompEntry() {
        return new UpsertVariantPricesStepResult.PriceCompensationEntry(
                "var-100",
                "SKU-1",
                "ps-100",
                false,
                false,
                "p-new",
                "p-old",
                "Old Price",
                "USD",
                new BigDecimal("25.00"),
                null,
                null,
                List.of()
        );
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
