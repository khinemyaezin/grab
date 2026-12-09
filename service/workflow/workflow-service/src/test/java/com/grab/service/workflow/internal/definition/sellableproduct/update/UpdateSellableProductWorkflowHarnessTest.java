package com.grab.service.workflow.internal.definition.sellableproduct.update;

import com.grab.service.contract.event.workflow.sellableproduct.shared.DescriptionInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.InventorySyncLineInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.MediaInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PricePair;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PublicationLineInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PublishTargetsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PublishedTarget;
import com.grab.service.contract.event.workflow.sellableproduct.shared.ResolvedVariant;
import com.grab.service.contract.event.workflow.sellableproduct.shared.SharedSellableProductStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.shared.SyncInventoryItemsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.SyncInventoryItemsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UnpublishTargetsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UpsertVariantPricesStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UpsertVariantPricesStepResult;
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
    void executesUpdateWavesAndAssemblesTerminalResult() {
        String executionId = "exec-update-1";
        UpdateSellableProductInput input = new UpdateSellableProductInput(
                MERCHANT_ID,
                ACTOR_ID,
                "prod-100",
                new UpdateSellableProductInput.ProductInput(
                        "Classic Tee Updated",
                        "cat-1",
                        "NEW",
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
                List.of(new InventorySyncLineInput(
                        "SKU-1",
                        "loc-1",
                        "inv-100",
                        "ADJUST",
                        null,
                        new InventorySyncLineInput.AdjustInventoryInput(42, "CORRECTION")
                )),
                List.of(new PublicationLineInput("SKU-1", "sc-1")),
                List.of(new PublicationLineInput("SKU-1", "sc-old")),
                List.of(new MediaInput(null, "staged/1.jpg", "image/jpeg", 0)),
                List.of(new DescriptionInput(null, "overview", "Overview", "Updated body"))
        );

        StartWorkflowCommand startCommand = new StartWorkflowCommand(
                UpdateSellableProductStepDescriptors.WORKFLOW_NAME,
                UpdateSellableProductStepDescriptors.WORKFLOW_VERSION,
                UpdateSellableProductStepDescriptors.PAYLOAD_VERSION,
                MERCHANT_ID,
                "idem-update-1",
                input,
                executionId
        );
        RuntimeStartResult started = harness.runtime().start(startCommand, NOW);
        assertThat(started.execution().state().status()).isEqualTo(ExecutionStatus.RUNNING);

        int cursor = 0;
        List<WorkflowDispatch> wave1 = newDispatches(cursor);
        cursor += wave1.size();
        assertThat(wave1).hasSize(1);
        WorkflowDispatch updateProductDispatch = wave1.get(0);
        assertThat(updateProductDispatch.operation()).isEqualTo(UpdateSellableProductStepDescriptors.OP_UPDATE_PRODUCT);
        UpdateProductStepRequest updateReq = (UpdateProductStepRequest) updateProductDispatch.input();
        assertThat(updateReq.productId()).isEqualTo("prod-100");
        succeed(executionId, updateProductDispatch, new UpdateProductStepResult(
                "prod-100",
                "ACTIVE",
                List.of(new ResolvedVariant("var-100", "SKU-1"))
        ));

        List<WorkflowDispatch> wave2 = newDispatches(cursor);
        cursor += wave2.size();
        Set<String> wave2Ops = wave2.stream().map(WorkflowDispatch::operation).collect(java.util.stream.Collectors.toSet());
        assertThat(wave2Ops).containsExactlyInAnyOrder(
                UpdateSellableProductStepDescriptors.OP_UPDATE_MEDIA,
                SharedSellableProductStepDescriptors.OP_UPSERT_VARIANT_PRICES,
                SharedSellableProductStepDescriptors.OP_SYNC_INVENTORY_ITEMS,
                UpdateSellableProductStepDescriptors.OP_UNPUBLISH_TARGETS_FORWARD
        );

        succeed(executionId, findByOp(wave2, UpdateSellableProductStepDescriptors.OP_UPDATE_MEDIA), WorkflowUnit.INSTANCE);
        List<WorkflowDispatch> afterMedia = newDispatches(cursor);
        cursor += afterMedia.size();
        assertThat(afterMedia).hasSize(1);
        assertThat(afterMedia.get(0).operation()).isEqualTo(UpdateSellableProductStepDescriptors.OP_UPDATE_DESCRIPTIONS);
        succeed(executionId, afterMedia.get(0), WorkflowUnit.INSTANCE);

        WorkflowDispatch pricingDispatch = findByOp(wave2, SharedSellableProductStepDescriptors.OP_UPSERT_VARIANT_PRICES);
        UpsertVariantPricesStepRequest pricingReq = (UpsertVariantPricesStepRequest) pricingDispatch.input();
        assertThat(pricingReq.lines().get(0).variantId()).isEqualTo("var-100");
        succeed(executionId, pricingDispatch, new UpsertVariantPricesStepResult(
                List.of(new PricePair("var-100", "SKU-1", "ps-100"))
        ));

        WorkflowDispatch invDispatch = findByOp(wave2, SharedSellableProductStepDescriptors.OP_SYNC_INVENTORY_ITEMS);
        SyncInventoryItemsStepRequest invReq = (SyncInventoryItemsStepRequest) invDispatch.input();
        assertThat(invReq.lines().get(0).variantId()).isEqualTo("var-100");
        succeed(executionId, invDispatch, new SyncInventoryItemsStepResult(List.of("inv-100")));

        succeed(
                executionId,
                findByOp(wave2, UpdateSellableProductStepDescriptors.OP_UNPUBLISH_TARGETS_FORWARD),
                new UnpublishTargetsStepResult(List.of(new PublishedTarget("var-100", "sc-old")))
        );

        List<WorkflowDispatch> wave3 = newDispatches(cursor);
        cursor += wave3.size();
        Set<String> wave3Ops = wave3.stream().map(WorkflowDispatch::operation).collect(java.util.stream.Collectors.toSet());
        assertThat(wave3Ops).containsExactlyInAnyOrder(
                SharedSellableProductStepDescriptors.OP_ASSERT_PUBLICATION_TARGETS,
                SharedSellableProductStepDescriptors.OP_ASSERT_PRODUCT_PUBLISHABLE,
                SharedSellableProductStepDescriptors.OP_ASSERT_STOCK_PATHS
        );
        for (WorkflowDispatch assertion : wave3) {
            succeed(executionId, assertion, WorkflowUnit.INSTANCE);
        }

        List<WorkflowDispatch> wave4 = newDispatches(cursor);
        assertThat(wave4).hasSize(1);
        assertThat(wave4.get(0).operation()).isEqualTo(SharedSellableProductStepDescriptors.OP_PUBLISH_TARGETS);
        succeed(executionId, wave4.get(0), new PublishTargetsStepResult(
                List.of(new PublishedTarget("var-100", "sc-1"))
        ));

        WorkflowExecutionState finalState = loadState(executionId);
        assertThat(finalState.status()).isEqualTo(ExecutionStatus.COMPLETED);
        UpdateSellableProductResult result = (UpdateSellableProductResult) finalState.result();
        assertThat(result.productId()).isEqualTo("prod-100");
        assertThat(result.pricePairs()).containsExactly(
                new PricePair("var-100", "SKU-1", "ps-100")
        );
        assertThat(result.inventoryItemIds()).containsExactly("inv-100");
        assertThat(result.publishedTargets()).containsExactly(
                new PublishedTarget("var-100", "sc-1")
        );
    }

    @Test
    void validateStart_rejectsInvalidFieldsAndDuplicates() {
        UpdateSellableProductInput.ProductInput validProduct = new UpdateSellableProductInput.ProductInput(
                "Classic Tee",
                "cat-1",
                "NEW",
                "classic-tee",
                "ACTIVE",
                new UpdateSellableProductInput.VariantSyncInput("LEAVE_AS_IS", List.of(), List.of())
        );

        UpdateSellableProductInput badIntent = new UpdateSellableProductInput(
                MERCHANT_ID,
                ACTOR_ID,
                "prod-100",
                new UpdateSellableProductInput.ProductInput(
                        "Classic Tee",
                        "cat-1",
                        "NEW",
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
