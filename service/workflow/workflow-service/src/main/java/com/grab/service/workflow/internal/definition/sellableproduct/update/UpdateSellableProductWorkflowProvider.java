package com.grab.service.workflow.internal.definition.sellableproduct.update;

import com.grab.service.contract.event.workflow.sellableproduct.shared.AssertProductPublishableStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AssertPublicationTargetsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AssertStockPathsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.InventorySyncLineInput;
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
import com.grab.service.contract.event.workflow.sellableproduct.shared.SyncInventoryItemsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.SyncInventoryItemsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UnpublishTargetsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UpsertVariantPricesStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UpsertVariantPricesStepResult;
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
import java.util.LinkedHashSet;
import java.util.List;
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

    public static final String STEP_UPDATE_PRODUCT = "update-product";
    public static final String WAVE_SYNC_RESOURCES = "sync-resources";
    public static final String GROUP_CATALOG_METADATA = "catalog-metadata";
    public static final String STEP_UPDATE_MEDIA = "update-media";
    public static final String STEP_UPDATE_DESCRIPTIONS = "update-descriptions";
    public static final String STEP_UPSERT_PRICING = "upsert-pricing";
    public static final String STEP_SYNC_INVENTORY = "sync-inventory";
    public static final String STEP_UNPUBLISH_TARGETS = "unpublish-targets";
    public static final String WAVE_ASSERT_PUBLICATION = "assert-publication";
    public static final String STEP_ASSERT_SALES_CHANNELS = "assert-sales-channels";
    public static final String STEP_ASSERT_PRODUCT_PUBLISHABLE = "assert-product-publishable";
    public static final String STEP_ASSERT_STOCK_PATHS = "assert-stock-paths";
    public static final String STEP_PUBLISH_TARGETS = "publish-targets";

    private static final String STATUS_ACTIVE = "ACTIVE";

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

        StepRef<UpdateProductStepResult> updateProductRef = builder
                .step(STEP_UPDATE_PRODUCT, UpdateSellableProductStepDescriptors.UPDATE_PRODUCT)
                .input(UpdateSellableProductWorkflowProvider::toUpdateProductRequest);

        ParallelScope<UpdateSellableProductInput> syncWave = builder.parallel(WAVE_SYNC_RESOURCES);
        SequentialScope<UpdateSellableProductInput> catalogMetadataGroup = syncWave.group(GROUP_CATALOG_METADATA);
        catalogMetadataGroup
                .step(STEP_UPDATE_MEDIA, UpdateSellableProductStepDescriptors.UPDATE_MEDIA)
                .when(UpdateSellableProductWorkflowProvider::hasMedias)
                .input(UpdateSellableProductWorkflowProvider::toReplaceMediaRequest);
        catalogMetadataGroup
                .step(STEP_UPDATE_DESCRIPTIONS, UpdateSellableProductStepDescriptors.UPDATE_DESCRIPTIONS)
                .when(UpdateSellableProductWorkflowProvider::hasDescriptions)
                .input(UpdateSellableProductWorkflowProvider::toReplaceDescriptionsRequest);

        StepRef<UpsertVariantPricesStepResult> upsertPricingRef = syncWave
                .step(STEP_UPSERT_PRICING, SharedSellableProductStepDescriptors.UPSERT_VARIANT_PRICES)
                .when(UpdateSellableProductWorkflowProvider::hasPricingLines)
                .input(ctx -> toUpsertPricingRequest(ctx, updateProductRef));

        StepRef<SyncInventoryItemsStepResult> syncInventoryRef = syncWave
                .step(STEP_SYNC_INVENTORY, SharedSellableProductStepDescriptors.SYNC_INVENTORY_ITEMS)
                .when(UpdateSellableProductWorkflowProvider::hasInventoryLines)
                .input(ctx -> toSyncInventoryRequest(ctx, updateProductRef));

        syncWave
                .step(STEP_UNPUBLISH_TARGETS, UpdateSellableProductStepDescriptors.UNPUBLISH_TARGETS_FORWARD)
                .when(UpdateSellableProductWorkflowProvider::hasUnpublishLines)
                .input(ctx -> toUnpublishTargetsRequest(ctx, updateProductRef));

        ParallelScope<UpdateSellableProductInput> assertPublicationWave = builder
                .parallel(WAVE_ASSERT_PUBLICATION)
                .when(UpdateSellableProductWorkflowProvider::shouldPublish);
        assertPublicationWave
                .step(STEP_ASSERT_SALES_CHANNELS, SharedSellableProductStepDescriptors.ASSERT_PUBLICATION_TARGETS)
                .input(UpdateSellableProductWorkflowProvider::toAssertPublicationTargetsRequest);
        assertPublicationWave
                .step(STEP_ASSERT_PRODUCT_PUBLISHABLE, SharedSellableProductStepDescriptors.ASSERT_PRODUCT_PUBLISHABLE)
                .input(UpdateSellableProductWorkflowProvider::toAssertProductPublishableRequest);
        assertPublicationWave
                .step(STEP_ASSERT_STOCK_PATHS, SharedSellableProductStepDescriptors.ASSERT_STOCK_PATHS)
                .input(UpdateSellableProductWorkflowProvider::toAssertStockPathsRequest);

        StepRef<PublishTargetsStepResult> publishTargetsRef = builder
                .step(STEP_PUBLISH_TARGETS, SharedSellableProductStepDescriptors.PUBLISH_TARGETS)
                .when(UpdateSellableProductWorkflowProvider::shouldPublish)
                .input(ctx -> toPublishTargetsRequest(ctx, updateProductRef));

        return builder.returns(
                UpdateSellableProductResult.class,
                ctx -> toWorkflowResult(ctx, updateProductRef, upsertPricingRef, syncInventoryRef, publishTargetsRef)
        );
    }

    private static boolean hasMedias(StepContext<UpdateSellableProductInput> ctx) {
        return ctx.input().medias() != null;
    }

    private static boolean hasDescriptions(StepContext<UpdateSellableProductInput> ctx) {
        return ctx.input().descriptions() != null;
    }

    private static boolean hasPricingLines(StepContext<UpdateSellableProductInput> ctx) {
        List<UpdateSellableProductInput.PricingLineInput> lines = ctx.input().pricingLines();
        return lines != null && !lines.isEmpty();
    }

    private static boolean hasInventoryLines(StepContext<UpdateSellableProductInput> ctx) {
        List<InventorySyncLineInput> lines = ctx.input().inventoryLines();
        return lines != null && !lines.isEmpty();
    }

    private static boolean hasUnpublishLines(StepContext<UpdateSellableProductInput> ctx) {
        List<PublicationLineInput> lines = ctx.input().unpublishLines();
        return lines != null && !lines.isEmpty();
    }

    private static boolean shouldPublish(StepContext<UpdateSellableProductInput> ctx) {
        UpdateSellableProductInput input = ctx.input();
        String status = input.product().status();
        if (!STATUS_ACTIVE.equalsIgnoreCase(status)) {
            return false;
        }
        List<PublicationLineInput> lines = input.publicationLines();
        return lines != null && !lines.isEmpty();
    }

    private static UpdateProductStepRequest toUpdateProductRequest(StepContext<UpdateSellableProductInput> ctx) {
        UpdateSellableProductInput input = ctx.input();
        return new UpdateProductStepRequest(input.merchantId(), input.productId(), input.product());
    }

    private static ReplaceMediaStepRequest toReplaceMediaRequest(StepContext<UpdateSellableProductInput> ctx) {
        UpdateSellableProductInput input = ctx.input();
        return new ReplaceMediaStepRequest(input.merchantId(), input.productId(), List.copyOf(input.medias()));
    }

    private static ReplaceDescriptionsStepRequest toReplaceDescriptionsRequest(
            StepContext<UpdateSellableProductInput> ctx
    ) {
        UpdateSellableProductInput input = ctx.input();
        return new ReplaceDescriptionsStepRequest(
                input.merchantId(),
                input.productId(),
                List.copyOf(input.descriptions())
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
            String variantId = line.variantId() != null && !line.variantId().isBlank()
                    ? line.variantId()
                    : VariantSkuResolver.requireVariantId(variantIdsBySku, line.sku());
            List<PriceRuleInput> safeRules = line.rules() == null
                    ? List.of()
                    : List.copyOf(line.rules());
            mapped.add(new UpsertVariantPricesStepRequest.PriceAssignmentLine(
                    variantId,
                    line.sku(),
                    line.title(),
                    line.currencyCode(),
                    line.amount(),
                    line.minQuantity(),
                    line.maxQuantity(),
                    safeRules
            ));
        }
        return new UpsertVariantPricesStepRequest(input.merchantId(), input.productId(), List.copyOf(mapped));
    }

    private static SyncInventoryItemsStepRequest toSyncInventoryRequest(
            StepContext<UpdateSellableProductInput> ctx,
            StepRef<UpdateProductStepResult> updateProductRef
    ) {
        UpdateSellableProductInput input = ctx.input();
        UpdateProductStepResult updated = ctx.get(updateProductRef);
        Map<String, String> variantIdsBySku = VariantSkuResolver.indexVariantIdsBySku(updated.variants());
        List<SyncInventoryItemsStepRequest.SyncInventoryLine> mapped = new ArrayList<>();
        for (InventorySyncLineInput line : input.inventoryLines()) {
            String variantId = variantIdsBySku.get(line.sku());
            mapped.add(new SyncInventoryItemsStepRequest.SyncInventoryLine(
                    variantId,
                    line.sku(),
                    line.locationId(),
                    line.inventoryItemId(),
                    line.op(),
                    line.create(),
                    line.adjust()
            ));
        }
        return new SyncInventoryItemsStepRequest(input.merchantId(), input.actorId(), List.copyOf(mapped));
    }

    private static UnpublishTargetsStepRequest toUnpublishTargetsRequest(
            StepContext<UpdateSellableProductInput> ctx,
            StepRef<UpdateProductStepResult> updateProductRef
    ) {
        UpdateSellableProductInput input = ctx.input();
        UpdateProductStepResult updated = ctx.get(updateProductRef);
        Map<String, String> variantIdsBySku = VariantSkuResolver.indexVariantIdsBySku(updated.variants());
        List<PublishedTarget> targets = new ArrayList<>();
        for (PublicationLineInput line : input.unpublishLines()) {
            String variantId = VariantSkuResolver.requireVariantId(variantIdsBySku, line.sku());
            targets.add(new PublishedTarget(variantId, line.salesChannelId()));
        }
        return new UnpublishTargetsStepRequest(input.merchantId(), input.productId(), List.copyOf(targets));
    }

    private static AssertPublicationTargetsStepRequest toAssertPublicationTargetsRequest(
            StepContext<UpdateSellableProductInput> ctx
    ) {
        UpdateSellableProductInput input = ctx.input();
        return new AssertPublicationTargetsStepRequest(input.merchantId(), distinctChannelIds(input.publicationLines()));
    }

    private static AssertProductPublishableStepRequest toAssertProductPublishableRequest(
            StepContext<UpdateSellableProductInput> ctx
    ) {
        UpdateSellableProductInput input = ctx.input();
        return new AssertProductPublishableStepRequest(input.merchantId(), input.productId());
    }

    private static AssertStockPathsStepRequest toAssertStockPathsRequest(StepContext<UpdateSellableProductInput> ctx) {
        UpdateSellableProductInput input = ctx.input();
        Set<String> trackedSkus = new LinkedHashSet<>();
        if (input.publicationLines() != null) {
            for (PublicationLineInput line : input.publicationLines()) {
                trackedSkus.add(line.sku());
            }
        }
        return new AssertStockPathsStepRequest(
                input.merchantId(),
                distinctChannelIds(input.publicationLines()),
                List.copyOf(trackedSkus)
        );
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
            targets.add(new PublishedTarget(variantId, line.salesChannelId()));
        }
        return new PublishTargetsStepRequest(input.merchantId(), input.productId(), List.copyOf(targets));
    }

    private static UpdateSellableProductResult toWorkflowResult(
            StepContext<UpdateSellableProductInput> ctx,
            StepRef<UpdateProductStepResult> updateProductRef,
            StepRef<UpsertVariantPricesStepResult> upsertPricingRef,
            StepRef<SyncInventoryItemsStepResult> syncInventoryRef,
            StepRef<PublishTargetsStepResult> publishTargetsRef
    ) {
        UpdateProductStepResult updated = ctx.get(updateProductRef);
        List<ResolvedVariant> variants = updated.variants() == null
                ? List.of()
                : List.copyOf(updated.variants());

        Optional<UpsertVariantPricesStepResult> pricingOpt = ctx.find(upsertPricingRef);
        List<PricePair> pricePairs = pricingOpt
                .map(UpsertVariantPricesStepResult::pricePairs)
                .map(List::copyOf)
                .orElse(List.of());

        Optional<SyncInventoryItemsStepResult> inventoryOpt = ctx.find(syncInventoryRef);
        List<String> inventoryItemIds = inventoryOpt
                .map(SyncInventoryItemsStepResult::inventoryItemIds)
                .map(List::copyOf)
                .orElse(List.of());

        Optional<PublishTargetsStepResult> publishOpt = ctx.find(publishTargetsRef);
        List<PublishedTarget> publishedTargets = publishOpt
                .map(PublishTargetsStepResult::publishedTargets)
                .map(List::copyOf)
                .orElse(List.of());

        return new UpdateSellableProductResult(
                updated.productId(),
                variants,
                pricePairs,
                inventoryItemIds,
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
