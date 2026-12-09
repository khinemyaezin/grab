package com.grab.service.workflow.internal.definition.sellableproduct.updatevariant;

import com.grab.service.contract.event.workflow.sellableproduct.create.CreateInventoryItemsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateInventoryItemsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AdjustInventoryItemsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AdjustInventoryItemsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AssertStockPathsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.InventorySyncLineInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PricePair;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PriceRuleInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.SharedSellableProductStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UpsertVariantPricesStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UpsertVariantPricesStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.AssertVariantUpdatableStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.AssertVariantUpdatableStepResult;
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

    public static final String STEP_ASSERT_VARIANT_UPDATABLE = "assert-variant-updatable";
    public static final String STEP_ASSERT_STOCK_PATHS = "assert-stock-paths";
    public static final String STEP_UPDATE_VARIANT = "update-variant";
    public static final String WAVE_SYNC_VARIANT_RESOURCES = "sync-variant-resources";
    public static final String STEP_UPSERT_VARIANT_PRICE = "upsert-variant-price";
    public static final String STEP_CREATE_VARIANT_INVENTORY = "create-variant-inventory";
    public static final String STEP_ADJUST_VARIANT_INVENTORY = "adjust-variant-inventory";

    private static final String OP_CREATE = "CREATE";
    private static final String OP_ADJUST = "ADJUST";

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

        StepRef<AssertVariantUpdatableStepResult> assertVariantRef = builder
                .step(STEP_ASSERT_VARIANT_UPDATABLE, UpdateProductVariantStepDescriptors.ASSERT_VARIANT_UPDATABLE)
                .input(UpdateProductVariantWorkflowProvider::toAssertVariantUpdatableRequest);

        builder
                .step(STEP_ASSERT_STOCK_PATHS, SharedSellableProductStepDescriptors.ASSERT_STOCK_PATHS)
                .when(ctx -> requiresStockPathCheck(ctx, assertVariantRef))
                .input(ctx -> toAssertStockPathsRequest(ctx, assertVariantRef));

        StepRef<UpdateVariantStepResult> updateVariantRef = builder
                .step(STEP_UPDATE_VARIANT, UpdateProductVariantStepDescriptors.UPDATE_VARIANT)
                .input(UpdateProductVariantWorkflowProvider::toUpdateVariantRequest);

        ParallelScope<UpdateProductVariantInput> syncWave = builder.parallel(WAVE_SYNC_VARIANT_RESOURCES);
        StepRef<UpsertVariantPricesStepResult> upsertPriceRef = syncWave
                .step(STEP_UPSERT_VARIANT_PRICE, SharedSellableProductStepDescriptors.UPSERT_VARIANT_PRICES)
                .when(UpdateProductVariantWorkflowProvider::hasPrice)
                .input(UpdateProductVariantWorkflowProvider::toUpsertPriceRequest);

        StepRef<CreateInventoryItemsStepResult> createInventoryRef = syncWave
                .step(STEP_CREATE_VARIANT_INVENTORY, SharedSellableProductStepDescriptors.CREATE_INVENTORY_ITEMS)
                .when(UpdateProductVariantWorkflowProvider::hasCreateInventoryLines)
                .input(UpdateProductVariantWorkflowProvider::toCreateInventoryRequest);

        StepRef<AdjustInventoryItemsStepResult> adjustInventoryRef = builder
                .step(STEP_ADJUST_VARIANT_INVENTORY, SharedSellableProductStepDescriptors.ADJUST_INVENTORY_ITEMS)
                .when(UpdateProductVariantWorkflowProvider::hasAdjustInventoryLines)
                .input(UpdateProductVariantWorkflowProvider::toAdjustInventoryRequest);

        return builder.returns(
                UpdateProductVariantResult.class,
                ctx -> toWorkflowResult(
                        ctx,
                        updateVariantRef,
                        upsertPriceRef,
                        createInventoryRef,
                        adjustInventoryRef
                )
        );
    }

    private static boolean requiresStockPathCheck(
            StepContext<UpdateProductVariantInput> ctx,
            StepRef<AssertVariantUpdatableStepResult> assertVariantRef
    ) {
        UpdateProductVariantInput input = ctx.input();
        if (!Boolean.TRUE.equals(input.manageInventory())) {
            return false;
        }
        AssertVariantUpdatableStepResult asserted = ctx.get(assertVariantRef);
        if (asserted.currentManageInventory()) {
            return false;
        }
        List<String> channels = asserted.publishedSalesChannelIds();
        return channels != null && !channels.isEmpty();
    }

    private static boolean hasPrice(StepContext<UpdateProductVariantInput> ctx) {
        return ctx.input().price() != null;
    }

    private static boolean hasCreateInventoryLines(StepContext<UpdateProductVariantInput> ctx) {
        return hasInventoryLinesWithOp(ctx.input().inventoryLines(), OP_CREATE);
    }

    private static boolean hasAdjustInventoryLines(StepContext<UpdateProductVariantInput> ctx) {
        return hasInventoryLinesWithOp(ctx.input().inventoryLines(), OP_ADJUST);
    }

    private static boolean hasInventoryLinesWithOp(List<InventorySyncLineInput> lines, String expectedOp) {
        if (lines == null || lines.isEmpty()) {
            return false;
        }
        for (InventorySyncLineInput line : lines) {
            if (line != null && expectedOp.equalsIgnoreCase(line.op())) {
                return true;
            }
        }
        return false;
    }

    private static AssertVariantUpdatableStepRequest toAssertVariantUpdatableRequest(
            StepContext<UpdateProductVariantInput> ctx
    ) {
        UpdateProductVariantInput input = ctx.input();
        return new AssertVariantUpdatableStepRequest(
                input.merchantId(),
                input.productId(),
                input.variantId(),
                input.sku()
        );
    }

    private static AssertStockPathsStepRequest toAssertStockPathsRequest(
            StepContext<UpdateProductVariantInput> ctx,
            StepRef<AssertVariantUpdatableStepResult> assertVariantRef
    ) {
        UpdateProductVariantInput input = ctx.input();
        AssertVariantUpdatableStepResult asserted = ctx.get(assertVariantRef);
        List<String> channelIds = List.copyOf(asserted.publishedSalesChannelIds());
        List<String> trackedSkus = List.of(input.sku());
        return new AssertStockPathsStepRequest(input.merchantId(), channelIds, trackedSkus);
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

    private static CreateInventoryItemsStepRequest toCreateInventoryRequest(StepContext<UpdateProductVariantInput> ctx) {
        UpdateProductVariantInput input = ctx.input();
        List<CreateInventoryItemsStepRequest.InventoryItemLine> mapped = new ArrayList<>();
        for (InventorySyncLineInput line : input.inventoryLines()) {
            if (!OP_CREATE.equalsIgnoreCase(line.op())) {
                continue;
            }
            String sku = line.sku() != null && !line.sku().isBlank() ? line.sku() : input.sku();
            InventorySyncLineInput.CreateInventoryInput create = line.create();
            CreateInventoryItemsStepRequest.InventoryItemLine itemLine =
                    new CreateInventoryItemsStepRequest.InventoryItemLine(
                            input.variantId(),
                            sku,
                            line.locationId(),
                            create.initialQuantity(),
                            create.safetyStock(),
                            create.reorderPoint(),
                            create.reorderQuantity(),
                            create.maxStock()
                    );
            mapped.add(itemLine);
        }
        return new CreateInventoryItemsStepRequest(input.merchantId(), input.actorId(), List.copyOf(mapped));
    }

    private static AdjustInventoryItemsStepRequest toAdjustInventoryRequest(StepContext<UpdateProductVariantInput> ctx) {
        UpdateProductVariantInput input = ctx.input();
        List<AdjustInventoryItemsStepRequest.AdjustLine> mapped = new ArrayList<>();
        for (InventorySyncLineInput line : input.inventoryLines()) {
            if (!OP_ADJUST.equalsIgnoreCase(line.op())) {
                continue;
            }
            InventorySyncLineInput.AdjustInventoryInput adjust = line.adjust();
            AdjustInventoryItemsStepRequest.AdjustLine adjustLine =
                    new AdjustInventoryItemsStepRequest.AdjustLine(
                            line.inventoryItemId(),
                            adjust.newOnHandQuantity(),
                            adjust.reason()
                    );
            mapped.add(adjustLine);
        }
        return new AdjustInventoryItemsStepRequest(input.merchantId(), input.actorId(), List.copyOf(mapped));
    }

    private static UpdateProductVariantResult toWorkflowResult(
            StepContext<UpdateProductVariantInput> ctx,
            StepRef<UpdateVariantStepResult> updateVariantRef,
            StepRef<UpsertVariantPricesStepResult> upsertPriceRef,
            StepRef<CreateInventoryItemsStepResult> createInventoryRef,
            StepRef<AdjustInventoryItemsStepResult> adjustInventoryRef
    ) {
        UpdateVariantStepResult updated = ctx.get(updateVariantRef);
        Optional<UpsertVariantPricesStepResult> priceOpt = ctx.find(upsertPriceRef);
        PricePair pricePair = priceOpt
                .map(UpsertVariantPricesStepResult::pricePairs)
                .filter(list -> !list.isEmpty())
                .map(List::getFirst)
                .orElse(null);

        List<String> inventoryItemIds = new ArrayList<>();
        Optional<CreateInventoryItemsStepResult> createInvOpt = ctx.find(createInventoryRef);
        if (createInvOpt.isPresent() && createInvOpt.get().inventoryItemIds() != null) {
            inventoryItemIds.addAll(createInvOpt.get().inventoryItemIds());
        }
        Optional<AdjustInventoryItemsStepResult> adjustInvOpt = ctx.find(adjustInventoryRef);
        if (adjustInvOpt.isPresent() && adjustInvOpt.get().inventoryItemIds() != null) {
            inventoryItemIds.addAll(adjustInvOpt.get().inventoryItemIds());
        }

        return new UpdateProductVariantResult(
                updated.productId(),
                updated.variantId(),
                updated.sku(),
                true,
                pricePair,
                List.copyOf(inventoryItemIds),
                0,
                false
        );
    }
}
