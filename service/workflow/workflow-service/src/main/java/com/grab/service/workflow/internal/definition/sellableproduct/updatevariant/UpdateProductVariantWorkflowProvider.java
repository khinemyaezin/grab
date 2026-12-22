package com.grab.service.workflow.internal.definition.sellableproduct.updatevariant;

import com.grab.service.contract.event.workflow.sellableproduct.create.CreateInventoryItemsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateInventoryItemsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AdjustInventoryItemsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AdjustInventoryItemsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AssertProductPublishableStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AssertPublicationTargetsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AssertStockPathsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.InventorySyncLineInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PricePair;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PriceRuleInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PublishTargetsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PublishTargetsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PublishedTarget;
import com.grab.service.contract.event.workflow.sellableproduct.shared.SharedSellableProductStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UnpublishTargetsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UpsertVariantPricesStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UpsertVariantPricesStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateSellableProductStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.AssertVariantUpdatableStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.AssertVariantUpdatableStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateProductVariantInput;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateProductVariantResult;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateProductVariantStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateVariantStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateVariantStepResult;
import io.workflow.domain.core.identity.Workflow;
import io.workflow.domain.definition.dsl.ParallelScope;
import io.workflow.domain.definition.dsl.SequentialScope;
import io.workflow.domain.definition.dsl.WorkflowBuilder;
import io.workflow.domain.definition.model.StepContext;
import io.workflow.domain.definition.model.StepRef;
import io.workflow.domain.definition.model.WorkflowDefinition;
import io.workflow.domain.runtime.registry.WorkflowDefinitionProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Component
public final class UpdateProductVariantWorkflowProvider
        implements WorkflowDefinitionProvider<UpdateProductVariantInput, UpdateProductVariantResult> {

    public static final Workflow IDENTITY = new Workflow(
            UpdateProductVariantStepDescriptors.WORKFLOW_NAME,
            UpdateProductVariantStepDescriptors.WORKFLOW_VERSION,
            UpdateProductVariantStepDescriptors.PAYLOAD_VERSION
    );

    public static final String WAVE_PRE_FLIGHT_ASSERTIONS = "pre-flight-assertions";
    public static final String STEP_ASSERT_VARIANT_UPDATABLE = "assert-variant-updatable";
    public static final String STEP_ASSERT_PRODUCT_PUBLISHABLE = "assert-product-publishable";
    public static final String STEP_ASSERT_SALES_CHANNELS = "assert-sales-channels";
    public static final String STEP_ASSERT_STOCK_PATHS = "assert-stock-paths";
    public static final String STEP_UPDATE_VARIANT = "update-variant";
    public static final String WAVE_SYNC_VARIANT_RESOURCES = "sync-variant-resources";
    public static final String STEP_UPSERT_VARIANT_PRICE = "upsert-variant-price";
    public static final String STEP_CREATE_VARIANT_INVENTORY = "create-variant-inventory";
    public static final String GROUP_CHANNEL_SYNC = "channel-sync";
    public static final String STEP_PUBLISH_TARGETS = "publish-targets";
    public static final String STEP_UNPUBLISH_TARGETS = "unpublish-targets";
    public static final String STEP_ADJUST_VARIANT_INVENTORY = "adjust-variant-inventory";

    private static final String OP_CREATE = "CREATE";
    private static final String OP_ADJUST = "ADJUST";
    private static final String OP_UPSERT = "UPSERT";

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

        ParallelScope<UpdateProductVariantInput> preFlightWave = builder.parallel(WAVE_PRE_FLIGHT_ASSERTIONS);
        StepRef<AssertVariantUpdatableStepResult> assertVariantRef = preFlightWave
                .step(STEP_ASSERT_VARIANT_UPDATABLE, UpdateProductVariantStepDescriptors.ASSERT_VARIANT_UPDATABLE)
                .input(UpdateProductVariantWorkflowProvider::toAssertVariantUpdatableRequest);
        preFlightWave
                .step(STEP_ASSERT_PRODUCT_PUBLISHABLE, SharedSellableProductStepDescriptors.ASSERT_PRODUCT_PUBLISHABLE)
                .when(UpdateProductVariantWorkflowProvider::hasPublishChannels)
                .input(UpdateProductVariantWorkflowProvider::toAssertProductPublishableRequest);
        preFlightWave
                .step(STEP_ASSERT_SALES_CHANNELS, SharedSellableProductStepDescriptors.ASSERT_PUBLICATION_TARGETS)
                .when(UpdateProductVariantWorkflowProvider::hasChannelChanges)
                .input(UpdateProductVariantWorkflowProvider::toAssertPublicationTargetsRequest);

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

        SequentialScope<UpdateProductVariantInput> channelSyncGroup = builder
                .group(GROUP_CHANNEL_SYNC)
                .when(UpdateProductVariantWorkflowProvider::hasChannelChanges);
        channelSyncGroup
                .step(STEP_PUBLISH_TARGETS, SharedSellableProductStepDescriptors.PUBLISH_TARGETS)
                .when(UpdateProductVariantWorkflowProvider::hasPublishChannels)
                .input(UpdateProductVariantWorkflowProvider::toPublishTargetsRequest);
        channelSyncGroup
                .step(STEP_UNPUBLISH_TARGETS, UpdateSellableProductStepDescriptors.UNPUBLISH_TARGETS)
                .when(UpdateProductVariantWorkflowProvider::hasUnpublishChannels)
                .input(UpdateProductVariantWorkflowProvider::toUnpublishTargetsRequest);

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

    private static boolean hasPublishChannels(StepContext<UpdateProductVariantInput> ctx) {
        List<String> publishChannels = ctx.input().publishSalesChannelIds();
        return publishChannels != null && !publishChannels.isEmpty();
    }

    private static boolean hasUnpublishChannels(StepContext<UpdateProductVariantInput> ctx) {
        List<String> unpublishChannels = ctx.input().unpublishSalesChannelIds();
        return unpublishChannels != null && !unpublishChannels.isEmpty();
    }

    private static boolean hasChannelChanges(StepContext<UpdateProductVariantInput> ctx) {
        return hasPublishChannels(ctx) || hasUnpublishChannels(ctx);
    }

    private static boolean requiresStockPathCheck(
            StepContext<UpdateProductVariantInput> ctx,
            StepRef<AssertVariantUpdatableStepResult> assertVariantRef
    ) {
        UpdateProductVariantInput input = ctx.input();
        AssertVariantUpdatableStepResult asserted = ctx.get(assertVariantRef);
        boolean nextTracked = input.manageInventory() != null
                ? input.manageInventory()
                : asserted.currentManageInventory();
        if (!nextTracked) {
            return false;
        }
        List<String> targetChannels = collectStockCheckChannels(input, asserted);
        return !targetChannels.isEmpty();
    }

    private static List<String> collectStockCheckChannels(
            UpdateProductVariantInput input,
            AssertVariantUpdatableStepResult asserted
    ) {
        Set<String> channelIds = new LinkedHashSet<>();
        boolean enablingTracking = Boolean.TRUE.equals(input.manageInventory()) && !asserted.currentManageInventory();
        if (enablingTracking && asserted.publishedSalesChannelIds() != null) {
            channelIds.addAll(asserted.publishedSalesChannelIds());
        }
        if (input.publishSalesChannelIds() != null) {
            channelIds.addAll(input.publishSalesChannelIds());
        }
        if (input.unpublishSalesChannelIds() != null) {
            channelIds.removeAll(input.unpublishSalesChannelIds());
        }
        return List.copyOf(channelIds);
    }

    private static boolean hasPrice(StepContext<UpdateProductVariantInput> ctx) {
        return ctx.input().price() != null;
    }

    private static boolean hasCreateInventoryLines(StepContext<UpdateProductVariantInput> ctx) {
        return hasInventoryLinesWithOp(ctx.input().inventoryLines(), OP_CREATE);
    }

    private static boolean hasAdjustInventoryLines(StepContext<UpdateProductVariantInput> ctx) {
        return hasInventoryLinesWithOp(ctx.input().inventoryLines(), OP_ADJUST)
                || hasInventoryLinesWithOp(ctx.input().inventoryLines(), OP_UPSERT);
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
                input.sku().trim(),
                input.expectedProductVersion(),
                input.expectedVariantVersion()
        );
    }

    private static AssertProductPublishableStepRequest toAssertProductPublishableRequest(
            StepContext<UpdateProductVariantInput> ctx
    ) {
        UpdateProductVariantInput input = ctx.input();
        String merchantId = input.merchantId();
        String productId = input.productId();
        return new AssertProductPublishableStepRequest(merchantId, productId);
    }

    private static AssertPublicationTargetsStepRequest toAssertPublicationTargetsRequest(
            StepContext<UpdateProductVariantInput> ctx
    ) {
        UpdateProductVariantInput input = ctx.input();
        List<String> publishChannels = input.publishSalesChannelIds() == null
                ? List.of()
                : List.copyOf(input.publishSalesChannelIds());
        List<String> unpublishChannels = input.unpublishSalesChannelIds() == null
                ? List.of()
                : List.copyOf(input.unpublishSalesChannelIds());
        return new AssertPublicationTargetsStepRequest(
                input.merchantId(),
                publishChannels,
                unpublishChannels
        );
    }

    private static AssertStockPathsStepRequest toAssertStockPathsRequest(
            StepContext<UpdateProductVariantInput> ctx,
            StepRef<AssertVariantUpdatableStepResult> assertVariantRef
    ) {
        UpdateProductVariantInput input = ctx.input();
        AssertVariantUpdatableStepResult asserted = ctx.get(assertVariantRef);
        List<String> channelIds = collectStockCheckChannels(input, asserted);
        List<String> trackedSkus = List.of(input.sku().trim());
        return new AssertStockPathsStepRequest(input.merchantId(), channelIds, trackedSkus);
    }

    private static UpdateVariantStepRequest toUpdateVariantRequest(StepContext<UpdateProductVariantInput> ctx) {
        UpdateProductVariantInput input = ctx.input();
        return new UpdateVariantStepRequest(
                input.merchantId(),
                input.productId(),
                input.variantId(),
                input.sku().trim(),
                input.barcode(),
                input.manageInventory(),
                input.expectedProductVersion(),
                input.expectedVariantVersion()
        );
    }

    private static PublishTargetsStepRequest toPublishTargetsRequest(StepContext<UpdateProductVariantInput> ctx) {
        UpdateProductVariantInput input = ctx.input();
        List<PublishedTarget> targets = input.publishSalesChannelIds().stream()
                .map(channelId -> new PublishedTarget(input.variantId(), channelId))
                .toList();
        return new PublishTargetsStepRequest(input.merchantId(), input.productId(), targets);
    }

    private static UnpublishTargetsStepRequest toUnpublishTargetsRequest(StepContext<UpdateProductVariantInput> ctx) {
        UpdateProductVariantInput input = ctx.input();
        List<PublishedTarget> targets = input.unpublishSalesChannelIds().stream()
                .map(channelId -> new PublishedTarget(input.variantId(), channelId))
                .toList();
        return new UnpublishTargetsStepRequest(input.merchantId(), input.productId(), targets);
    }

    private static UpsertVariantPricesStepRequest toUpsertPriceRequest(StepContext<UpdateProductVariantInput> ctx) {
        UpdateProductVariantInput input = ctx.input();
        UpdateProductVariantInput.PriceInput price = input.price();
        List<PriceRuleInput> safeRules = price.rules() == null
                ? List.of()
                : List.copyOf(price.rules());
        UpsertVariantPricesStepRequest.PriceAssignmentLine line = new UpsertVariantPricesStepRequest.PriceAssignmentLine(
                input.variantId(),
                input.sku().trim(),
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
            String sku = line.sku() != null && !line.sku().isBlank() ? line.sku().trim() : input.sku().trim();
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
            if (line == null) {
                continue;
            }
            boolean isAdjust = OP_ADJUST.equalsIgnoreCase(line.op());
            boolean isUpsert = OP_UPSERT.equalsIgnoreCase(line.op());
            if (!isAdjust && !isUpsert) {
                continue;
            }
            InventorySyncLineInput.AdjustInventoryInput adjust = line.adjust();
            String sku = line.sku() != null && !line.sku().isBlank() ? line.sku().trim() : input.sku().trim();
            AdjustInventoryItemsStepRequest.AdjustLine adjustLine =
                    new AdjustInventoryItemsStepRequest.AdjustLine(
                            line.inventoryItemId(),
                            isUpsert ? input.variantId() : null,
                            sku,
                            line.locationId(),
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
