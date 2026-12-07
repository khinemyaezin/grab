package com.grab.service.workflow.internal.definition.sellableproduct;

import com.grab.service.contract.event.workflow.sellableproduct.ApplyStatusStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.AssertProductPublishableStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.AssertPublicationTargetsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.AssertStockPathsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.CreateInventoryItemsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.CreateInventoryItemsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.CreateProductSetStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.CreateProductSetStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.CreateSellableProductInput;
import com.grab.service.contract.event.workflow.sellableproduct.CreateSellableProductResult;
import com.grab.service.contract.event.workflow.sellableproduct.CreateVariantPriceSetsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.CreateVariantPriceSetsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.PublishTargetsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.PublishTargetsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.ReplaceDescriptionsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.ReplaceMediaStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.SellableProductStepDescriptors;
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
public final class CreateSellableProductWorkflowProvider
        implements WorkflowDefinitionProvider<CreateSellableProductInput, CreateSellableProductResult> {

    public static final Workflow IDENTITY = new Workflow(
            SellableProductStepDescriptors.WORKFLOW_NAME,
            SellableProductStepDescriptors.WORKFLOW_VERSION,
            SellableProductStepDescriptors.PAYLOAD_VERSION
    );

    public static final String STEP_CREATE_PRODUCT_SET = "create-product-set";
    public static final String WAVE_PROVISION_RESOURCES = "provision-resources";
    public static final String GROUP_CATALOG_METADATA = "catalog-metadata";
    public static final String STEP_REPLACE_MEDIA = "replace-media";
    public static final String STEP_REPLACE_DESCRIPTIONS = "replace-descriptions";
    public static final String STEP_CREATE_PRICING = "create-pricing";
    public static final String STEP_CREATE_INVENTORY = "create-inventory";
    public static final String STEP_APPLY_STATUS = "apply-status";
    public static final String WAVE_ASSERT_PUBLICATION = "assert-publication";
    public static final String STEP_ASSERT_SALES_CHANNELS = "assert-sales-channels";
    public static final String STEP_ASSERT_PRODUCT_PUBLISHABLE = "assert-product-publishable";
    public static final String STEP_ASSERT_STOCK_PATHS = "assert-stock-paths";
    public static final String STEP_PUBLISH_TARGETS = "publish-targets";

    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String STATUS_DRAFT = "DRAFT";

    private final WorkflowDefinition<CreateSellableProductInput, CreateSellableProductResult> definition;

    public CreateSellableProductWorkflowProvider() {
        this.definition = buildDefinition();
    }

    @Override
    public Workflow identity() {
        return IDENTITY;
    }

    @Override
    public WorkflowDefinition<CreateSellableProductInput, CreateSellableProductResult> definition() {
        return definition;
    }

    @Override
    public void validateStart(String callerScope, CreateSellableProductInput input) {
        CreateSellableProductValidator.validateStart(callerScope, input);
    }

    private WorkflowDefinition<CreateSellableProductInput, CreateSellableProductResult> buildDefinition() {
        WorkflowBuilder<CreateSellableProductInput> builder = WorkflowBuilder.create(
                IDENTITY,
                CreateSellableProductInput.class
        );

        StepRef<CreateProductSetStepResult> createProductRef = builder
                .step(STEP_CREATE_PRODUCT_SET, SellableProductStepDescriptors.CREATE_PRODUCT_SET)
                .input(CreateSellableProductWorkflowProvider::toCreateProductSetRequest);

        ParallelScope<CreateSellableProductInput> provisionWave = builder.parallel(WAVE_PROVISION_RESOURCES);
        SequentialScope<CreateSellableProductInput> catalogMetadataGroup = provisionWave.group(GROUP_CATALOG_METADATA);
        catalogMetadataGroup
                .step(STEP_REPLACE_MEDIA, SellableProductStepDescriptors.REPLACE_MEDIA)
                .when(CreateSellableProductWorkflowProvider::hasMedias)
                .undoneBy(createProductRef)
                .input(ctx -> toReplaceMediaRequest(ctx, createProductRef));
        catalogMetadataGroup
                .step(STEP_REPLACE_DESCRIPTIONS, SellableProductStepDescriptors.REPLACE_DESCRIPTIONS)
                .when(CreateSellableProductWorkflowProvider::hasDescriptions)
                .undoneBy(createProductRef)
                .input(ctx -> toReplaceDescriptionsRequest(ctx, createProductRef));

        StepRef<CreateVariantPriceSetsStepResult> createPricingRef = provisionWave
                .step(STEP_CREATE_PRICING, SellableProductStepDescriptors.CREATE_VARIANT_PRICE_SETS)
                .when(CreateSellableProductWorkflowProvider::hasPricingLines)
                .input(ctx -> toCreatePricingRequest(ctx, createProductRef));

        StepRef<CreateInventoryItemsStepResult> createInventoryRef = provisionWave
                .step(STEP_CREATE_INVENTORY, SellableProductStepDescriptors.CREATE_INVENTORY_ITEMS)
                .when(CreateSellableProductWorkflowProvider::hasInventoryLines)
                .input(ctx -> toCreateInventoryRequest(ctx, createProductRef));

        builder
                .step(STEP_APPLY_STATUS, SellableProductStepDescriptors.APPLY_STATUS)
                .when(CreateSellableProductWorkflowProvider::hasRequestedStatusChange)
                .undoneBy(createProductRef)
                .input(ctx -> toApplyStatusRequest(ctx, createProductRef));

        ParallelScope<CreateSellableProductInput> assertPublicationWave = builder
                .parallel(WAVE_ASSERT_PUBLICATION)
                .when(CreateSellableProductWorkflowProvider::shouldPublish);
        assertPublicationWave
                .step(STEP_ASSERT_SALES_CHANNELS, SellableProductStepDescriptors.ASSERT_PUBLICATION_TARGETS)
                .input(CreateSellableProductWorkflowProvider::toAssertPublicationTargetsRequest);
        assertPublicationWave
                .step(STEP_ASSERT_PRODUCT_PUBLISHABLE, SellableProductStepDescriptors.ASSERT_PRODUCT_PUBLISHABLE)
                .input(ctx -> toAssertProductPublishableRequest(ctx, createProductRef));
        assertPublicationWave
                .step(STEP_ASSERT_STOCK_PATHS, SellableProductStepDescriptors.ASSERT_STOCK_PATHS)
                .input(CreateSellableProductWorkflowProvider::toAssertStockPathsRequest);

        StepRef<PublishTargetsStepResult> publishTargetsRef = builder
                .step(STEP_PUBLISH_TARGETS, SellableProductStepDescriptors.PUBLISH_TARGETS)
                .when(CreateSellableProductWorkflowProvider::shouldPublish)
                .input(ctx -> toPublishTargetsRequest(ctx, createProductRef));

        return builder.returns(
                CreateSellableProductResult.class,
                ctx -> toWorkflowResult(ctx, createProductRef, createPricingRef, createInventoryRef, publishTargetsRef)
        );
    }

    private static boolean hasMedias(StepContext<CreateSellableProductInput> ctx) {
        CreateSellableProductInput input = ctx.input();
        List<CreateSellableProductInput.MediaInput> medias = input.medias();
        return medias != null && !medias.isEmpty();
    }

    private static boolean hasDescriptions(StepContext<CreateSellableProductInput> ctx) {
        CreateSellableProductInput input = ctx.input();
        List<CreateSellableProductInput.DescriptionInput> descriptions = input.descriptions();
        return descriptions != null && !descriptions.isEmpty();
    }

    private static boolean hasPricingLines(StepContext<CreateSellableProductInput> ctx) {
        CreateSellableProductInput input = ctx.input();
        List<CreateSellableProductInput.PricingLineInput> pricingLines = input.pricingLines();
        return pricingLines != null && !pricingLines.isEmpty();
    }

    private static boolean hasInventoryLines(StepContext<CreateSellableProductInput> ctx) {
        CreateSellableProductInput input = ctx.input();
        List<CreateSellableProductInput.InventoryLineInput> inventoryLines = input.inventoryLines();
        return inventoryLines != null && !inventoryLines.isEmpty();
    }

    private static boolean hasRequestedStatusChange(StepContext<CreateSellableProductInput> ctx) {
        CreateSellableProductInput input = ctx.input();
        CreateSellableProductInput.ProductInput product = input.product();
        String status = product.status();
        if (status == null || status.isBlank()) {
            return false;
        }
        return !STATUS_DRAFT.equalsIgnoreCase(status);
    }

    private static boolean shouldPublish(StepContext<CreateSellableProductInput> ctx) {
        CreateSellableProductInput input = ctx.input();
        CreateSellableProductInput.ProductInput product = input.product();
        String status = product.status();
        boolean isActive = STATUS_ACTIVE.equalsIgnoreCase(status);
        if (!isActive) {
            return false;
        }
        List<CreateSellableProductInput.PublicationLineInput> publicationLines = input.publicationLines();
        return publicationLines != null && !publicationLines.isEmpty();
    }

    private static CreateProductSetStepRequest toCreateProductSetRequest(StepContext<CreateSellableProductInput> ctx) {
        CreateSellableProductInput input = ctx.input();
        CreateSellableProductInput.ProductInput requested = input.product();
        CreateSellableProductInput.ProductInput draftProduct = new CreateSellableProductInput.ProductInput(
                requested.name(),
                requested.categoryId(),
                requested.condition(),
                requested.slug(),
                STATUS_DRAFT,
                requested.variants()
        );
        List<CreateSellableProductInput.VariantTypeInput> variantTypes = input.variantTypes();
        List<CreateSellableProductInput.VariantTypeInput> safeVariantTypes = variantTypes == null
                ? List.of()
                : List.copyOf(variantTypes);
        return new CreateProductSetStepRequest(input.merchantId(), draftProduct, safeVariantTypes);
    }

    private static ReplaceMediaStepRequest toReplaceMediaRequest(
            StepContext<CreateSellableProductInput> ctx,
            StepRef<CreateProductSetStepResult> createProductRef
    ) {
        CreateSellableProductInput input = ctx.input();
        CreateProductSetStepResult created = ctx.get(createProductRef);
        List<CreateSellableProductInput.MediaInput> medias = List.copyOf(input.medias());
        return new ReplaceMediaStepRequest(input.merchantId(), created.productId(), medias);
    }

    private static ReplaceDescriptionsStepRequest toReplaceDescriptionsRequest(
            StepContext<CreateSellableProductInput> ctx,
            StepRef<CreateProductSetStepResult> createProductRef
    ) {
        CreateSellableProductInput input = ctx.input();
        CreateProductSetStepResult created = ctx.get(createProductRef);
        List<CreateSellableProductInput.DescriptionInput> descriptions = List.copyOf(input.descriptions());
        return new ReplaceDescriptionsStepRequest(input.merchantId(), created.productId(), descriptions);
    }

    private static CreateVariantPriceSetsStepRequest toCreatePricingRequest(
            StepContext<CreateSellableProductInput> ctx,
            StepRef<CreateProductSetStepResult> createProductRef
    ) {
        CreateSellableProductInput input = ctx.input();
        CreateProductSetStepResult created = ctx.get(createProductRef);
        Map<String, String> variantIdsBySku = VariantSkuResolver.indexVariantIdsBySku(created);
        List<CreateSellableProductInput.PricingLineInput> inputLines = input.pricingLines();
        List<CreateVariantPriceSetsStepRequest.PricingAssignmentLine> mappedLines = new ArrayList<>();
        for (CreateSellableProductInput.PricingLineInput line : inputLines) {
            String variantId = VariantSkuResolver.requireVariantId(variantIdsBySku, line.sku());
            List<CreateSellableProductInput.PriceRuleInput> rules = line.rules();
            List<CreateSellableProductInput.PriceRuleInput> safeRules = rules == null ? List.of() : List.copyOf(rules);
            CreateVariantPriceSetsStepRequest.PricingAssignmentLine assignmentLine =
                    new CreateVariantPriceSetsStepRequest.PricingAssignmentLine(
                            variantId,
                            line.sku(),
                            line.title(),
                            line.currencyCode(),
                            line.amount(),
                            line.minQuantity(),
                            line.maxQuantity(),
                            safeRules
                    );
            mappedLines.add(assignmentLine);
        }
        List<CreateVariantPriceSetsStepRequest.PricingAssignmentLine> immutableLines = List.copyOf(mappedLines);
        return new CreateVariantPriceSetsStepRequest(input.merchantId(), created.productId(), immutableLines);
    }

    private static CreateInventoryItemsStepRequest toCreateInventoryRequest(
            StepContext<CreateSellableProductInput> ctx,
            StepRef<CreateProductSetStepResult> createProductRef
    ) {
        CreateSellableProductInput input = ctx.input();
        CreateProductSetStepResult created = ctx.get(createProductRef);
        Map<String, String> variantIdsBySku = VariantSkuResolver.indexVariantIdsBySku(created);
        List<CreateSellableProductInput.InventoryLineInput> inputLines = input.inventoryLines();
        List<CreateInventoryItemsStepRequest.InventoryItemLine> mappedLines = new ArrayList<>();
        for (CreateSellableProductInput.InventoryLineInput line : inputLines) {
            String variantId = VariantSkuResolver.requireVariantId(variantIdsBySku, line.sku());
            CreateInventoryItemsStepRequest.InventoryItemLine itemLine =
                    new CreateInventoryItemsStepRequest.InventoryItemLine(
                            variantId,
                            line.sku(),
                            line.locationId(),
                            line.initialQuantity(),
                            line.safetyStock(),
                            line.reorderPoint(),
                            line.reorderQuantity(),
                            line.maxStock()
                    );
            mappedLines.add(itemLine);
        }
        List<CreateInventoryItemsStepRequest.InventoryItemLine> immutableLines = List.copyOf(mappedLines);
        return new CreateInventoryItemsStepRequest(input.merchantId(), input.actorId(), immutableLines);
    }

    private static ApplyStatusStepRequest toApplyStatusRequest(
            StepContext<CreateSellableProductInput> ctx,
            StepRef<CreateProductSetStepResult> createProductRef
    ) {
        CreateSellableProductInput input = ctx.input();
        CreateProductSetStepResult created = ctx.get(createProductRef);
        CreateSellableProductInput.ProductInput product = input.product();
        return new ApplyStatusStepRequest(input.merchantId(), created.productId(), product.status());
    }

    private static AssertPublicationTargetsStepRequest toAssertPublicationTargetsRequest(
            StepContext<CreateSellableProductInput> ctx
    ) {
        CreateSellableProductInput input = ctx.input();
        List<String> channelIds = distinctSalesChannelIds(input.publicationLines());
        return new AssertPublicationTargetsStepRequest(input.merchantId(), channelIds);
    }

    private static AssertProductPublishableStepRequest toAssertProductPublishableRequest(
            StepContext<CreateSellableProductInput> ctx,
            StepRef<CreateProductSetStepResult> createProductRef
    ) {
        CreateSellableProductInput input = ctx.input();
        CreateProductSetStepResult created = ctx.get(createProductRef);
        return new AssertProductPublishableStepRequest(input.merchantId(), created.productId());
    }

    private static AssertStockPathsStepRequest toAssertStockPathsRequest(StepContext<CreateSellableProductInput> ctx) {
        CreateSellableProductInput input = ctx.input();
        List<String> channelIds = distinctSalesChannelIds(input.publicationLines());
        List<String> trackedSkus = resolveTrackedPublicationSkus(input);
        return new AssertStockPathsStepRequest(input.merchantId(), channelIds, trackedSkus);
    }

    private static PublishTargetsStepRequest toPublishTargetsRequest(
            StepContext<CreateSellableProductInput> ctx,
            StepRef<CreateProductSetStepResult> createProductRef
    ) {
        CreateSellableProductInput input = ctx.input();
        CreateProductSetStepResult created = ctx.get(createProductRef);
        Map<String, String> variantIdsBySku = VariantSkuResolver.indexVariantIdsBySku(created);
        List<CreateSellableProductInput.PublicationLineInput> lines = input.publicationLines();
        List<CreateSellableProductResult.PublishedTarget> targets = new ArrayList<>();
        for (CreateSellableProductInput.PublicationLineInput line : lines) {
            String variantId = VariantSkuResolver.requireVariantId(variantIdsBySku, line.sku());
            CreateSellableProductResult.PublishedTarget target =
                    new CreateSellableProductResult.PublishedTarget(variantId, line.salesChannelId());
            targets.add(target);
        }
        List<CreateSellableProductResult.PublishedTarget> immutableTargets = List.copyOf(targets);
        return new PublishTargetsStepRequest(input.merchantId(), created.productId(), immutableTargets);
    }

    private static CreateSellableProductResult toWorkflowResult(
            StepContext<CreateSellableProductInput> ctx,
            StepRef<CreateProductSetStepResult> createProductRef,
            StepRef<CreateVariantPriceSetsStepResult> createPricingRef,
            StepRef<CreateInventoryItemsStepResult> createInventoryRef,
            StepRef<PublishTargetsStepResult> publishTargetsRef
    ) {
        CreateProductSetStepResult created = ctx.get(createProductRef);
        List<CreateSellableProductResult.ResolvedVariant> variants = created.variants() == null
                ? List.of()
                : List.copyOf(created.variants());

        Optional<CreateVariantPriceSetsStepResult> pricingOpt = ctx.find(createPricingRef);
        List<CreateSellableProductResult.PricePair> pricePairs = pricingOpt
                .map(CreateVariantPriceSetsStepResult::pricePairs)
                .map(List::copyOf)
                .orElse(List.of());

        Optional<CreateInventoryItemsStepResult> inventoryOpt = ctx.find(createInventoryRef);
        List<String> inventoryItemIds = inventoryOpt
                .map(CreateInventoryItemsStepResult::inventoryItemIds)
                .map(List::copyOf)
                .orElse(List.of());

        Optional<PublishTargetsStepResult> publishOpt = ctx.find(publishTargetsRef);
        List<CreateSellableProductResult.PublishedTarget> publishedTargets = publishOpt
                .map(PublishTargetsStepResult::publishedTargets)
                .map(List::copyOf)
                .orElse(List.of());

        return new CreateSellableProductResult(
                created.productId(),
                variants,
                pricePairs,
                inventoryItemIds,
                publishedTargets
        );
    }

    private static List<String> distinctSalesChannelIds(List<CreateSellableProductInput.PublicationLineInput> lines) {
        Set<String> channelIds = new LinkedHashSet<>();
        if (lines != null) {
            for (CreateSellableProductInput.PublicationLineInput line : lines) {
                channelIds.add(line.salesChannelId());
            }
        }
        return List.copyOf(channelIds);
    }

    private static List<String> resolveTrackedPublicationSkus(CreateSellableProductInput input) {
        Set<String> unmanagedSkus = new LinkedHashSet<>();
        CreateSellableProductInput.ProductInput product = input.product();
        for (CreateSellableProductInput.VariantInput variant : product.variants()) {
            if (Boolean.FALSE.equals(variant.manageInventory())) {
                unmanagedSkus.add(variant.sku());
            }
        }
        Set<String> trackedSkus = new LinkedHashSet<>();
        List<CreateSellableProductInput.PublicationLineInput> lines = input.publicationLines();
        if (lines != null) {
            for (CreateSellableProductInput.PublicationLineInput line : lines) {
                String sku = line.sku();
                if (!unmanagedSkus.contains(sku)) {
                    trackedSkus.add(sku);
                }
            }
        }
        return List.copyOf(trackedSkus);
    }
}
