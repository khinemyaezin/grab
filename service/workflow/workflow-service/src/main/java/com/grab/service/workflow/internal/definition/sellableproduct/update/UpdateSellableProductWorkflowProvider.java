package com.grab.service.workflow.internal.definition.sellableproduct.update;

import com.grab.service.contract.event.workflow.sellableproduct.create.ApplyStatusStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateInventoryItemsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateInventoryItemsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AdjustInventoryItemsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AdjustInventoryItemsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AssertProductPublishableStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AssertPublicationTargetsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AssertStockPathsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.DescriptionInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.InventorySyncLineInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.MediaInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PricePair;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PriceRuleInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PublicationLineInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PublishTargetsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PublishTargetsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PublishedTarget;
import com.grab.service.contract.event.workflow.sellableproduct.shared.ReplaceDescriptionsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.ReplaceMediaStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.ResolvedVariant;
import com.grab.service.contract.event.workflow.sellableproduct.shared.SharedSellableProductStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UnpublishTargetsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UpsertVariantPricesStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UpsertVariantPricesStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.update.AssertProductUpdatableStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.update.AssertProductUpdatableStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.update.FinalizeRemovedVariantsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateProductStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateProductStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateSellableProductInput;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateSellableProductResult;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateSellableProductStepDescriptors;
import com.grab.service.workflow.internal.definition.sellableproduct.shared.VariantSkuResolver;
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
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Component
public final class UpdateSellableProductWorkflowProvider
        implements WorkflowDefinitionProvider<UpdateSellableProductInput, UpdateSellableProductResult> {

    public static final Workflow IDENTITY = new Workflow(
            UpdateSellableProductStepDescriptors.WORKFLOW_NAME,
            UpdateSellableProductStepDescriptors.WORKFLOW_VERSION,
            UpdateSellableProductStepDescriptors.PAYLOAD_VERSION
    );

    public static final String WAVE_PRE_FLIGHT_ASSERTIONS = "pre-flight-assertions";
    public static final String STEP_ASSERT_PRODUCT_UPDATABLE = "assert-product-updatable";
    public static final String STEP_ASSERT_SALES_CHANNELS = "assert-sales-channels";
    public static final String STEP_ASSERT_STOCK_PATHS = "assert-stock-paths";
    public static final String STEP_UPDATE_PRODUCT = "update-product";
    public static final String WAVE_SYNC_RESOURCES = "sync-resources";
    public static final String GROUP_CATALOG_METADATA = "catalog-metadata";
    public static final String STEP_UPDATE_MEDIA = "update-media";
    public static final String STEP_UPDATE_DESCRIPTIONS = "update-descriptions";
    public static final String STEP_UPSERT_PRICING = "upsert-pricing";
    public static final String STEP_CREATE_INVENTORY = "create-inventory";
    public static final String STEP_APPLY_STATUS = "apply-status";
    public static final String STEP_ASSERT_PRODUCT_PUBLISHABLE = "assert-product-publishable";
    public static final String GROUP_CHANNEL_SYNC = "channel-sync";
    public static final String STEP_PUBLISH_TARGETS = "publish-targets";
    public static final String STEP_UNPUBLISH_TARGETS = "unpublish-targets";
    public static final String STEP_ADJUST_INVENTORY = "adjust-inventory";
    public static final String STEP_FINALIZE_REMOVED_VARIANTS = "finalize-removed-variants";

    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String OP_CREATE = "CREATE";
    private static final String OP_ADJUST = "ADJUST";
    private static final String OP_UPSERT = "UPSERT";

    private final WorkflowDefinition<UpdateSellableProductInput, UpdateSellableProductResult> definition;

    public UpdateSellableProductWorkflowProvider() {
        this.definition = buildDefinition();
    }

    @Override
    public Workflow identity() {
        return IDENTITY;
    }

    @Override
    public WorkflowDefinition<UpdateSellableProductInput, UpdateSellableProductResult> definition() {
        return definition;
    }

    @Override
    public void validateStart(String callerScope, UpdateSellableProductInput input) {
        UpdateSellableProductValidator.validateStart(callerScope, input);
    }

    private WorkflowDefinition<UpdateSellableProductInput, UpdateSellableProductResult> buildDefinition() {
        WorkflowBuilder<UpdateSellableProductInput> builder = WorkflowBuilder.create(
                IDENTITY,
                UpdateSellableProductInput.class
        );

        ParallelScope<UpdateSellableProductInput> preFlightWave = builder.parallel(WAVE_PRE_FLIGHT_ASSERTIONS);
        StepRef<AssertProductUpdatableStepResult> assertProductUpdatableRef = preFlightWave
                .step(STEP_ASSERT_PRODUCT_UPDATABLE, UpdateSellableProductStepDescriptors.ASSERT_PRODUCT_UPDATABLE)
                .input(UpdateSellableProductWorkflowProvider::toAssertProductUpdatableRequest);
        preFlightWave
                .step(STEP_ASSERT_SALES_CHANNELS, SharedSellableProductStepDescriptors.ASSERT_PUBLICATION_TARGETS)
                .when(UpdateSellableProductWorkflowProvider::hasSalesChannelAssertions)
                .input(UpdateSellableProductWorkflowProvider::toAssertPublicationTargetsRequest);

        builder
                .step(STEP_ASSERT_STOCK_PATHS, SharedSellableProductStepDescriptors.ASSERT_STOCK_PATHS)
                .when(ctx -> requiresStockPathCheck(ctx, assertProductUpdatableRef))
                .input(ctx -> toAssertStockPathsRequest(ctx, assertProductUpdatableRef));

        StepRef<UpdateProductStepResult> updateProductRef = builder
                .step(STEP_UPDATE_PRODUCT, UpdateSellableProductStepDescriptors.UPDATE_PRODUCT)
                .input(UpdateSellableProductWorkflowProvider::toUpdateProductRequest);

        ParallelScope<UpdateSellableProductInput> syncWave = builder.parallel(WAVE_SYNC_RESOURCES);
        SequentialScope<UpdateSellableProductInput> catalogMetadataGroup = syncWave.group(GROUP_CATALOG_METADATA);
        catalogMetadataGroup
                .step(STEP_UPDATE_MEDIA, SharedSellableProductStepDescriptors.REPLACE_MEDIA)
                .when(UpdateSellableProductWorkflowProvider::hasMedias)
                .undoneBy(updateProductRef)
                .input(UpdateSellableProductWorkflowProvider::toReplaceMediaRequest);
        catalogMetadataGroup
                .step(STEP_UPDATE_DESCRIPTIONS, SharedSellableProductStepDescriptors.REPLACE_DESCRIPTIONS)
                .when(UpdateSellableProductWorkflowProvider::hasDescriptions)
                .undoneBy(updateProductRef)
                .input(UpdateSellableProductWorkflowProvider::toReplaceDescriptionsRequest);

        StepRef<UpsertVariantPricesStepResult> upsertPricingRef = syncWave
                .step(STEP_UPSERT_PRICING, SharedSellableProductStepDescriptors.UPSERT_VARIANT_PRICES)
                .when(UpdateSellableProductWorkflowProvider::hasPricingLines)
                .input(ctx -> toUpsertPricingRequest(ctx, updateProductRef));

        StepRef<CreateInventoryItemsStepResult> createInventoryRef = syncWave
                .step(STEP_CREATE_INVENTORY, SharedSellableProductStepDescriptors.CREATE_INVENTORY_ITEMS)
                .when(UpdateSellableProductWorkflowProvider::hasCreateInventoryLines)
                .input(ctx -> toCreateInventoryRequest(ctx, updateProductRef));

        builder
                .step(STEP_APPLY_STATUS, SharedSellableProductStepDescriptors.APPLY_STATUS)
                .when(ctx -> hasStatusChange(ctx, assertProductUpdatableRef))
                .undoneBy(updateProductRef)
                .input(UpdateSellableProductWorkflowProvider::toApplyStatusRequest);

        builder
                .step(STEP_ASSERT_PRODUCT_PUBLISHABLE, SharedSellableProductStepDescriptors.ASSERT_PRODUCT_PUBLISHABLE)
                .when(UpdateSellableProductWorkflowProvider::shouldPublish)
                .input(UpdateSellableProductWorkflowProvider::toAssertProductPublishableRequest);

        SequentialScope<UpdateSellableProductInput> channelSyncGroup = builder
                .group(GROUP_CHANNEL_SYNC)
                .when(UpdateSellableProductWorkflowProvider::hasSalesChannelAssertions);
        StepRef<PublishTargetsStepResult> publishTargetsRef = channelSyncGroup
                .step(STEP_PUBLISH_TARGETS, SharedSellableProductStepDescriptors.PUBLISH_TARGETS)
                .when(UpdateSellableProductWorkflowProvider::shouldPublish)
                .input(ctx -> toPublishTargetsRequest(ctx, updateProductRef));
        channelSyncGroup
                .step(STEP_UNPUBLISH_TARGETS, UpdateSellableProductStepDescriptors.UNPUBLISH_TARGETS)
                .when(UpdateSellableProductWorkflowProvider::hasUnpublishLines)
                .input(ctx -> toUnpublishTargetsRequest(ctx, updateProductRef, assertProductUpdatableRef));

        StepRef<AdjustInventoryItemsStepResult> adjustInventoryRef = builder
                .step(STEP_ADJUST_INVENTORY, SharedSellableProductStepDescriptors.ADJUST_INVENTORY_ITEMS)
                .when(UpdateSellableProductWorkflowProvider::hasAdjustInventoryLines)
                .input(ctx -> toAdjustInventoryRequest(ctx, updateProductRef));

        builder
                .step(STEP_FINALIZE_REMOVED_VARIANTS, UpdateSellableProductStepDescriptors.FINALIZE_REMOVED_VARIANTS)
                .when(ctx -> hasPendingRemovedVariants(ctx, updateProductRef))
                .input(ctx -> toFinalizeRemovedVariantsRequest(ctx, updateProductRef));

        return builder.returns(
                UpdateSellableProductResult.class,
                ctx -> toWorkflowResult(
                        ctx,
                        updateProductRef,
                        upsertPricingRef,
                        createInventoryRef,
                        adjustInventoryRef,
                        publishTargetsRef
                )
        );
    }

    private static boolean hasSalesChannelAssertions(StepContext<UpdateSellableProductInput> ctx) {
        return shouldPublish(ctx) || hasUnpublishLines(ctx);
    }

    private static boolean requiresStockPathCheck(
            StepContext<UpdateSellableProductInput> ctx,
            StepRef<AssertProductUpdatableStepResult> assertProductUpdatableRef
    ) {
        if (!shouldPublish(ctx)) {
            return false;
        }
        List<String> trackedSkus = resolveTrackedPublishSkus(ctx, assertProductUpdatableRef);
        return !trackedSkus.isEmpty();
    }

    private static boolean hasMedias(StepContext<UpdateSellableProductInput> ctx) {
        UpdateSellableProductInput input = ctx.input();
        List<MediaInput> medias = input.medias();
        return medias != null;
    }

    private static boolean hasDescriptions(StepContext<UpdateSellableProductInput> ctx) {
        UpdateSellableProductInput input = ctx.input();
        List<DescriptionInput> descriptions = input.descriptions();
        return descriptions != null;
    }

    private static boolean hasPricingLines(StepContext<UpdateSellableProductInput> ctx) {
        UpdateSellableProductInput input = ctx.input();
        List<UpdateSellableProductInput.PricingLineInput> lines = input.pricingLines();
        return lines != null && !lines.isEmpty();
    }

    private static boolean hasCreateInventoryLines(StepContext<UpdateSellableProductInput> ctx) {
        UpdateSellableProductInput input = ctx.input();
        return hasInventoryLinesWithOp(input.inventoryLines(), OP_CREATE);
    }

    private static boolean hasAdjustInventoryLines(StepContext<UpdateSellableProductInput> ctx) {
        UpdateSellableProductInput input = ctx.input();
        return hasInventoryLinesWithOp(input.inventoryLines(), OP_ADJUST)
                || hasInventoryLinesWithOp(input.inventoryLines(), OP_UPSERT);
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

    private static boolean hasPendingRemovedVariants(
            StepContext<UpdateSellableProductInput> ctx,
            StepRef<UpdateProductStepResult> updateProductRef
    ) {
        Optional<UpdateProductStepResult> updatedOpt = ctx.find(updateProductRef);
        if (updatedOpt.isEmpty()) {
            return false;
        }
        List<String> removedIds = updatedOpt.get().pendingRemovedVariantIds();
        return removedIds != null && !removedIds.isEmpty();
    }

    private static boolean hasStatusChange(
            StepContext<UpdateSellableProductInput> ctx,
            StepRef<AssertProductUpdatableStepResult> assertProductUpdatableRef
    ) {
        UpdateSellableProductInput input = ctx.input();
        UpdateSellableProductInput.ProductInput product = input.product();
        String targetStatus = product.status();
        if (targetStatus == null || targetStatus.isBlank()) {
            return false;
        }
        AssertProductUpdatableStepResult asserted = ctx.get(assertProductUpdatableRef);
        String currentStatus = asserted.currentStatus();
        return currentStatus == null || !targetStatus.equalsIgnoreCase(currentStatus);
    }

    private static boolean hasUnpublishLines(StepContext<UpdateSellableProductInput> ctx) {
        UpdateSellableProductInput input = ctx.input();
        List<PublicationLineInput> lines = input.unpublishLines();
        return lines != null && !lines.isEmpty();
    }

    private static boolean shouldPublish(StepContext<UpdateSellableProductInput> ctx) {
        UpdateSellableProductInput input = ctx.input();
        UpdateSellableProductInput.ProductInput product = input.product();
        String status = product.status();
        if (!STATUS_ACTIVE.equalsIgnoreCase(status)) {
            return false;
        }
        List<PublicationLineInput> lines = input.publicationLines();
        return lines != null && !lines.isEmpty();
    }

    private static AssertProductUpdatableStepRequest toAssertProductUpdatableRequest(
            StepContext<UpdateSellableProductInput> ctx
    ) {
        UpdateSellableProductInput input = ctx.input();
        UpdateSellableProductInput.ProductInput product = input.product();
        return new AssertProductUpdatableStepRequest(
                input.merchantId(),
                input.productId(),
                product.categoryId(),
                product.status(),
                input.expectedProductVersion()
        );
    }

    private static AssertPublicationTargetsStepRequest toAssertPublicationTargetsRequest(
            StepContext<UpdateSellableProductInput> ctx
    ) {
        UpdateSellableProductInput input = ctx.input();
        List<String> publishChannels = shouldPublish(ctx)
                ? distinctChannelIds(input.publicationLines())
                : List.of();
        List<String> unpublishChannels = hasUnpublishLines(ctx)
                ? distinctChannelIds(input.unpublishLines())
                : List.of();
        return new AssertPublicationTargetsStepRequest(
                input.merchantId(),
                publishChannels,
                unpublishChannels
        );
    }

    private static AssertStockPathsStepRequest toAssertStockPathsRequest(
            StepContext<UpdateSellableProductInput> ctx,
            StepRef<AssertProductUpdatableStepResult> assertProductUpdatableRef
    ) {
        UpdateSellableProductInput input = ctx.input();
        List<String> channelIds = distinctChannelIds(input.publicationLines());
        List<String> trackedSkus = resolveTrackedPublishSkus(ctx, assertProductUpdatableRef);
        return new AssertStockPathsStepRequest(
                input.merchantId(),
                channelIds,
                trackedSkus
        );
    }

    private static List<String> resolveTrackedPublishSkus(
            StepContext<UpdateSellableProductInput> ctx,
            StepRef<AssertProductUpdatableStepResult> assertProductUpdatableRef
    ) {
        Map<String, Boolean> manageInventoryBySku = new HashMap<>();
        AssertProductUpdatableStepResult asserted = ctx.get(assertProductUpdatableRef);
        List<AssertProductUpdatableStepResult.VariantTrackingInfo> assertedVariants = asserted.variants();
        if (assertedVariants != null) {
            for (AssertProductUpdatableStepResult.VariantTrackingInfo variant : assertedVariants) {
                String normalizedSku = normalizeSku(variant.sku());
                if (normalizedSku != null) {
                    manageInventoryBySku.put(normalizedSku, variant.manageInventory());
                }
            }
        }
        UpdateSellableProductInput input = ctx.input();
        UpdateSellableProductInput.ProductInput product = input.product();
        UpdateSellableProductInput.VariantSyncInput variantSync = product.variantSync();
        if (variantSync != null && variantSync.overrides() != null) {
            for (UpdateSellableProductInput.VariantOverrideInput override : variantSync.overrides()) {
                String normalizedSku = normalizeSku(override.sku());
                Boolean overrideManageInventory = override.manageInventory();
                if (normalizedSku != null && overrideManageInventory != null) {
                    manageInventoryBySku.put(normalizedSku, overrideManageInventory);
                }
            }
        }
        Set<String> trackedSkus = new LinkedHashSet<>();
        List<PublicationLineInput> publicationLines = input.publicationLines();
        if (publicationLines != null) {
            for (PublicationLineInput line : publicationLines) {
                String sku = line.sku();
                String normalizedSku = normalizeSku(sku);
                Boolean managed = normalizedSku == null ? null : manageInventoryBySku.get(normalizedSku);
                if (!Boolean.FALSE.equals(managed)) {
                    trackedSkus.add(sku);
                }
            }
        }
        return List.copyOf(trackedSkus);
    }

    private static String normalizeSku(String sku) {
        if (sku == null || sku.isBlank()) {
            return null;
        }
        String trimmed = sku.trim();
        return trimmed.toLowerCase(Locale.ROOT);
    }

    private static UpdateProductStepRequest toUpdateProductRequest(StepContext<UpdateSellableProductInput> ctx) {
        UpdateSellableProductInput input = ctx.input();
        return new UpdateProductStepRequest(
                input.merchantId(),
                input.productId(),
                input.expectedProductVersion(),
                input.product()
        );
    }

    private static ReplaceMediaStepRequest toReplaceMediaRequest(StepContext<UpdateSellableProductInput> ctx) {
        UpdateSellableProductInput input = ctx.input();
        List<MediaInput> rawMedias = input.medias();
        List<MediaInput> copiedMedias = rawMedias == null ? List.of() : List.copyOf(rawMedias);
        return new ReplaceMediaStepRequest(input.merchantId(), input.productId(), copiedMedias);
    }

    private static ReplaceDescriptionsStepRequest toReplaceDescriptionsRequest(
            StepContext<UpdateSellableProductInput> ctx
    ) {
        UpdateSellableProductInput input = ctx.input();
        List<DescriptionInput> rawDescriptions = input.descriptions();
        List<DescriptionInput> copiedDescriptions = rawDescriptions == null
                ? List.of()
                : List.copyOf(rawDescriptions);
        return new ReplaceDescriptionsStepRequest(
                input.merchantId(),
                input.productId(),
                copiedDescriptions
        );
    }

    private static UpsertVariantPricesStepRequest toUpsertPricingRequest(
            StepContext<UpdateSellableProductInput> ctx,
            StepRef<UpdateProductStepResult> updateProductRef
    ) {
        UpdateSellableProductInput input = ctx.input();
        UpdateProductStepResult updated = ctx.get(updateProductRef);
        Map<String, String> variantIdsBySku = VariantSkuResolver.indexVariantIdsBySku(updated.variants());
        List<UpsertVariantPricesStepRequest.PriceAssignmentLine> mapped = new ArrayList<>();
        for (UpdateSellableProductInput.PricingLineInput line : input.pricingLines()) {
            String trimmedSku = line.sku().trim();
            String variantId = line.variantId() != null && !line.variantId().isBlank()
                    ? line.variantId()
                    : VariantSkuResolver.requireVariantId(variantIdsBySku, trimmedSku);
            List<PriceRuleInput> rawRules = line.rules();
            List<PriceRuleInput> safeRules = rawRules == null
                    ? List.of()
                    : List.copyOf(rawRules);
            UpsertVariantPricesStepRequest.PriceAssignmentLine assignmentLine =
                    new UpsertVariantPricesStepRequest.PriceAssignmentLine(
                            variantId,
                            trimmedSku,
                            line.title(),
                            line.currencyCode(),
                            line.amount(),
                            line.minQuantity(),
                            line.maxQuantity(),
                            safeRules
                    );
            mapped.add(assignmentLine);
        }
        return new UpsertVariantPricesStepRequest(input.merchantId(), input.productId(), List.copyOf(mapped));
    }

    private static CreateInventoryItemsStepRequest toCreateInventoryRequest(
            StepContext<UpdateSellableProductInput> ctx,
            StepRef<UpdateProductStepResult> updateProductRef
    ) {
        UpdateSellableProductInput input = ctx.input();
        UpdateProductStepResult updated = ctx.get(updateProductRef);
        Map<String, String> variantIdsBySku = VariantSkuResolver.indexVariantIdsBySku(updated.variants());
        List<CreateInventoryItemsStepRequest.InventoryItemLine> mapped = new ArrayList<>();
        for (InventorySyncLineInput line : input.inventoryLines()) {
            if (line == null || !OP_CREATE.equalsIgnoreCase(line.op())) {
                continue;
            }
            String trimmedSku = line.sku().trim();
            String variantId = VariantSkuResolver.requireVariantId(variantIdsBySku, trimmedSku);
            InventorySyncLineInput.CreateInventoryInput create = line.create();
            CreateInventoryItemsStepRequest.InventoryItemLine itemLine =
                    new CreateInventoryItemsStepRequest.InventoryItemLine(
                            variantId,
                            trimmedSku,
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

    private static AdjustInventoryItemsStepRequest toAdjustInventoryRequest(
            StepContext<UpdateSellableProductInput> ctx,
            StepRef<UpdateProductStepResult> updateProductRef
    ) {
        UpdateSellableProductInput input = ctx.input();
        UpdateProductStepResult updated = ctx.get(updateProductRef);
        Map<String, String> variantIdsBySku = VariantSkuResolver.indexVariantIdsBySku(updated.variants());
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
            String trimmedSku = line.sku() == null ? null : line.sku().trim();
            String variantId = isUpsert && trimmedSku != null && !trimmedSku.isBlank()
                    ? VariantSkuResolver.requireVariantId(variantIdsBySku, trimmedSku)
                    : null;
            AdjustInventoryItemsStepRequest.AdjustLine adjustLine =
                    new AdjustInventoryItemsStepRequest.AdjustLine(
                            line.inventoryItemId(),
                            variantId,
                            trimmedSku,
                            line.locationId(),
                            adjust.newOnHandQuantity(),
                            adjust.reason()
                    );
            mapped.add(adjustLine);
        }
        return new AdjustInventoryItemsStepRequest(input.merchantId(), input.actorId(), List.copyOf(mapped));
    }

    private static FinalizeRemovedVariantsStepRequest toFinalizeRemovedVariantsRequest(
            StepContext<UpdateSellableProductInput> ctx,
            StepRef<UpdateProductStepResult> updateProductRef
    ) {
        UpdateSellableProductInput input = ctx.input();
        UpdateProductStepResult updated = ctx.get(updateProductRef);
        List<String> rawIds = updated.pendingRemovedVariantIds();
        List<String> immutableIds = rawIds == null ? List.of() : List.copyOf(rawIds);
        return new FinalizeRemovedVariantsStepRequest(
                input.merchantId(),
                input.productId(),
                immutableIds
        );
    }

    private static ApplyStatusStepRequest toApplyStatusRequest(StepContext<UpdateSellableProductInput> ctx) {
        UpdateSellableProductInput input = ctx.input();
        UpdateSellableProductInput.ProductInput product = input.product();
        return new ApplyStatusStepRequest(input.merchantId(), input.productId(), product.status());
    }

    private static AssertProductPublishableStepRequest toAssertProductPublishableRequest(
            StepContext<UpdateSellableProductInput> ctx
    ) {
        UpdateSellableProductInput input = ctx.input();
        return new AssertProductPublishableStepRequest(input.merchantId(), input.productId());
    }

    private static PublishTargetsStepRequest toPublishTargetsRequest(
            StepContext<UpdateSellableProductInput> ctx,
            StepRef<UpdateProductStepResult> updateProductRef
    ) {
        UpdateSellableProductInput input = ctx.input();
        UpdateProductStepResult updated = ctx.get(updateProductRef);
        Map<String, String> variantIdsBySku = VariantSkuResolver.indexVariantIdsBySku(updated.variants());
        List<PublishedTarget> targets = new ArrayList<>();
        for (PublicationLineInput line : input.publicationLines()) {
            String variantId = VariantSkuResolver.requireVariantId(variantIdsBySku, line.sku());
            PublishedTarget target = new PublishedTarget(variantId, line.salesChannelId());
            targets.add(target);
        }
        return new PublishTargetsStepRequest(input.merchantId(), input.productId(), List.copyOf(targets));
    }

    private static UnpublishTargetsStepRequest toUnpublishTargetsRequest(
            StepContext<UpdateSellableProductInput> ctx,
            StepRef<UpdateProductStepResult> updateProductRef,
            StepRef<AssertProductUpdatableStepResult> assertProductUpdatableRef
    ) {
        UpdateSellableProductInput input = ctx.input();
        AssertProductUpdatableStepResult asserted = ctx.get(assertProductUpdatableRef);
        List<ResolvedVariant> preUpdateResolved = toResolvedVariants(asserted.variants());
        Map<String, String> variantIdsBySku = new LinkedHashMap<>(
                VariantSkuResolver.indexVariantIdsBySku(preUpdateResolved)
        );
        UpdateProductStepResult updated = ctx.get(updateProductRef);
        Map<String, String> updatedVariantIdsBySku = VariantSkuResolver.indexVariantIdsBySku(updated.variants());
        variantIdsBySku.putAll(updatedVariantIdsBySku);
        List<PublishedTarget> targets = new ArrayList<>();
        for (PublicationLineInput line : input.unpublishLines()) {
            String variantId = VariantSkuResolver.requireVariantId(variantIdsBySku, line.sku());
            PublishedTarget target = new PublishedTarget(variantId, line.salesChannelId());
            targets.add(target);
        }
        return new UnpublishTargetsStepRequest(input.merchantId(), input.productId(), List.copyOf(targets));
    }

    private static List<ResolvedVariant> toResolvedVariants(
            List<AssertProductUpdatableStepResult.VariantTrackingInfo> variants
    ) {
        if (variants == null || variants.isEmpty()) {
            return List.of();
        }
        List<ResolvedVariant> resolved = new ArrayList<>();
        for (AssertProductUpdatableStepResult.VariantTrackingInfo variant : variants) {
            ResolvedVariant mapped = new ResolvedVariant(variant.variantId(), variant.sku());
            resolved.add(mapped);
        }
        return resolved;
    }

    private static UpdateSellableProductResult toWorkflowResult(
            StepContext<UpdateSellableProductInput> ctx,
            StepRef<UpdateProductStepResult> updateProductRef,
            StepRef<UpsertVariantPricesStepResult> upsertPricingRef,
            StepRef<CreateInventoryItemsStepResult> createInventoryRef,
            StepRef<AdjustInventoryItemsStepResult> adjustInventoryRef,
            StepRef<PublishTargetsStepResult> publishTargetsRef
    ) {
        UpdateProductStepResult updated = ctx.get(updateProductRef);
        List<ResolvedVariant> rawVariants = updated.variants();
        List<ResolvedVariant> variants = rawVariants == null
                ? List.of()
                : List.copyOf(rawVariants);

        Optional<UpsertVariantPricesStepResult> pricingOpt = ctx.find(upsertPricingRef);
        List<PricePair> pricePairs = pricingOpt
                .map(UpsertVariantPricesStepResult::pricePairs)
                .map(List::copyOf)
                .orElse(List.of());

        List<String> inventoryItemIds = new ArrayList<>();
        Optional<CreateInventoryItemsStepResult> createInvOpt = ctx.find(createInventoryRef);
        if (createInvOpt.isPresent() && createInvOpt.get().inventoryItemIds() != null) {
            inventoryItemIds.addAll(createInvOpt.get().inventoryItemIds());
        }
        Optional<AdjustInventoryItemsStepResult> adjustInvOpt = ctx.find(adjustInventoryRef);
        if (adjustInvOpt.isPresent() && adjustInvOpt.get().inventoryItemIds() != null) {
            inventoryItemIds.addAll(adjustInvOpt.get().inventoryItemIds());
        }

        Optional<PublishTargetsStepResult> publishOpt = ctx.find(publishTargetsRef);
        List<PublishedTarget> publishedTargets = publishOpt
                .map(PublishTargetsStepResult::publishedTargets)
                .map(List::copyOf)
                .orElse(List.of());

        return new UpdateSellableProductResult(
                updated.productId(),
                variants,
                pricePairs,
                List.copyOf(inventoryItemIds),
                publishedTargets
        );
    }

    private static List<String> distinctChannelIds(List<PublicationLineInput> lines) {
        Set<String> channelIds = new LinkedHashSet<>();
        if (lines != null) {
            for (PublicationLineInput line : lines) {
                channelIds.add(line.salesChannelId());
            }
        }
        return List.copyOf(channelIds);
    }
}
