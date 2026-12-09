package com.grab.service.workflow.internal.definition.sellableproduct.updatevariant;

import com.grab.service.contract.event.workflow.sellableproduct.shared.InventorySyncLineInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PricePair;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PriceRuleInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.SharedSellableProductStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.shared.SyncInventoryItemsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.SyncInventoryItemsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UpsertVariantPricesStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UpsertVariantPricesStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateProductVariantInput;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateProductVariantResult;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateProductVariantStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateVariantStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateVariantStepResult;
import io.workflow.domain.core.identity.Workflow;
import io.workflow.domain.definition.dsl.ParallelScope;
import io.workflow.domain.definition.dsl.WorkflowBuilder;
import io.workflow.domain.definition.model.StepContext;
import io.workflow.domain.definition.model.StepRef;
import io.workflow.domain.definition.model.WorkflowDefinition;
import io.workflow.domain.runtime.registry.WorkflowDefinitionProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Component
public final class UpdateProductVariantWorkflowProvider
        implements WorkflowDefinitionProvider<UpdateProductVariantInput, UpdateProductVariantResult> {

    public static final Workflow IDENTITY = new Workflow(
            UpdateProductVariantStepDescriptors.WORKFLOW_NAME,
            UpdateProductVariantStepDescriptors.WORKFLOW_VERSION,
            UpdateProductVariantStepDescriptors.PAYLOAD_VERSION
    );

    public static final String STEP_UPDATE_VARIANT = "update-variant";
    public static final String WAVE_SYNC_VARIANT_RESOURCES = "sync-variant-resources";
    public static final String STEP_UPSERT_VARIANT_PRICE = "upsert-variant-price";
    public static final String STEP_SYNC_VARIANT_INVENTORY = "sync-variant-inventory";

    private final WorkflowDefinition<UpdateProductVariantInput, UpdateProductVariantResult> definition;

    public UpdateProductVariantWorkflowProvider() {
        this.definition = buildDefinition();
    }

    @Override
    public Workflow identity() {
        return IDENTITY;
    }

    @Override
    public WorkflowDefinition<UpdateProductVariantInput, UpdateProductVariantResult> definition() {
        return definition;
    }

    @Override
    public void validateStart(String callerScope, UpdateProductVariantInput input) {
        UpdateProductVariantValidator.validateStart(callerScope, input);
    }

    private WorkflowDefinition<UpdateProductVariantInput, UpdateProductVariantResult> buildDefinition() {
        WorkflowBuilder<UpdateProductVariantInput> builder = WorkflowBuilder.create(
                IDENTITY,
                UpdateProductVariantInput.class
        );

        StepRef<UpdateVariantStepResult> updateVariantRef = builder
                .step(STEP_UPDATE_VARIANT, UpdateProductVariantStepDescriptors.UPDATE_VARIANT)
                .input(UpdateProductVariantWorkflowProvider::toUpdateVariantRequest);

        ParallelScope<UpdateProductVariantInput> syncWave = builder.parallel(WAVE_SYNC_VARIANT_RESOURCES);
        StepRef<UpsertVariantPricesStepResult> upsertPriceRef = syncWave
                .step(STEP_UPSERT_VARIANT_PRICE, SharedSellableProductStepDescriptors.UPSERT_VARIANT_PRICES)
                .when(UpdateProductVariantWorkflowProvider::hasPrice)
                .input(UpdateProductVariantWorkflowProvider::toUpsertPriceRequest);

        StepRef<SyncInventoryItemsStepResult> syncInventoryRef = syncWave
                .step(STEP_SYNC_VARIANT_INVENTORY, SharedSellableProductStepDescriptors.SYNC_INVENTORY_ITEMS)
                .when(UpdateProductVariantWorkflowProvider::hasInventoryLines)
                .input(UpdateProductVariantWorkflowProvider::toSyncInventoryRequest);

        return builder.returns(
                UpdateProductVariantResult.class,
                ctx -> toWorkflowResult(ctx, updateVariantRef, upsertPriceRef, syncInventoryRef)
        );
    }

    private static boolean hasPrice(StepContext<UpdateProductVariantInput> ctx) {
        return ctx.input().price() != null;
    }

    private static boolean hasInventoryLines(StepContext<UpdateProductVariantInput> ctx) {
        List<InventorySyncLineInput> lines = ctx.input().inventoryLines();
        return lines != null && !lines.isEmpty();
    }

    private static UpdateVariantStepRequest toUpdateVariantRequest(StepContext<UpdateProductVariantInput> ctx) {
        UpdateProductVariantInput input = ctx.input();
        return new UpdateVariantStepRequest(
                input.merchantId(),
                input.productId(),
                input.variantId(),
                input.sku(),
                input.manageInventory()
        );
    }

    private static UpsertVariantPricesStepRequest toUpsertPriceRequest(StepContext<UpdateProductVariantInput> ctx) {
        UpdateProductVariantInput input = ctx.input();
        UpdateProductVariantInput.PriceInput price = input.price();
        List<PriceRuleInput> safeRules = price.rules() == null
                ? List.of()
                : List.copyOf(price.rules());
        UpsertVariantPricesStepRequest.PriceAssignmentLine line = new UpsertVariantPricesStepRequest.PriceAssignmentLine(
                input.variantId(),
                input.sku(),
                price.title(),
                price.currencyCode(),
                price.amount(),
                price.minQuantity(),
                price.maxQuantity(),
                safeRules
        );
        return new UpsertVariantPricesStepRequest(input.merchantId(), input.productId(), List.of(line));
    }

    private static SyncInventoryItemsStepRequest toSyncInventoryRequest(StepContext<UpdateProductVariantInput> ctx) {
        UpdateProductVariantInput input = ctx.input();
        List<SyncInventoryItemsStepRequest.SyncInventoryLine> mapped = new ArrayList<>();
        for (InventorySyncLineInput line : input.inventoryLines()) {
            mapped.add(new SyncInventoryItemsStepRequest.SyncInventoryLine(
                    input.variantId(),
                    line.sku() != null && !line.sku().isBlank() ? line.sku() : input.sku(),
                    line.locationId(),
                    line.inventoryItemId(),
                    line.op(),
                    line.create(),
                    line.adjust()
            ));
        }
        return new SyncInventoryItemsStepRequest(input.merchantId(), input.actorId(), List.copyOf(mapped));
    }

    private static UpdateProductVariantResult toWorkflowResult(
            StepContext<UpdateProductVariantInput> ctx,
            StepRef<UpdateVariantStepResult> updateVariantRef,
            StepRef<UpsertVariantPricesStepResult> upsertPriceRef,
            StepRef<SyncInventoryItemsStepResult> syncInventoryRef
    ) {
        UpdateVariantStepResult updated = ctx.get(updateVariantRef);
        Optional<UpsertVariantPricesStepResult> priceOpt = ctx.find(upsertPriceRef);
        PricePair pricePair = priceOpt
                .map(UpsertVariantPricesStepResult::pricePairs)
                .filter(list -> !list.isEmpty())
                .map(List::getFirst)
                .orElse(null);

        Optional<SyncInventoryItemsStepResult> invOpt = ctx.find(syncInventoryRef);
        List<String> inventoryItemIds = invOpt
                .map(SyncInventoryItemsStepResult::inventoryItemIds)
                .map(List::copyOf)
                .orElse(List.of());

        return new UpdateProductVariantResult(
                updated.productId(),
                updated.variantId(),
                updated.sku(),
                true,
                pricePair,
                inventoryItemIds,
                0,
                false
        );
    }
}
