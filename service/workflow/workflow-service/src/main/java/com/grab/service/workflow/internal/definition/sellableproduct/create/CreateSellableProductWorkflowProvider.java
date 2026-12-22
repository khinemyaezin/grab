package com.grab.service.workflow.internal.definition.sellableproduct.create;

import com.grab.service.contract.event.workflow.sellableproduct.create.ApplyStatusStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateInventoryItemsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateInventoryItemsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateProductSetStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateProductSetStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateSellableProductInput;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateSellableProductResult;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateSellableProductStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateVariantPriceSetsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateVariantPriceSetsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AssertProductPublishableStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AssertPublicationTargetsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AssertStockPathsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.DescriptionInput;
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
public final class CreateSellableProductWorkflowProvider
        implements WorkflowDefinitionProvider<CreateSellableProductInput, CreateSellableProductResult> {

    public static final Workflow IDENTITY = new Workflow(
            CreateSellableProductStepDescriptors.WORKFLOW_NAME,
            CreateSellableProductStepDescriptors.WORKFLOW_VERSION,
            CreateSellableProductStepDescriptors.PAYLOAD_VERSION
    );

    public static final String WAVE_PRE_FLIGHT_ASSERTIONS = "pre-flight-assertions";
    public static final String STEP_CREATE_PRODUCT_SET = "create-product-set";
    public static final String WAVE_PROVISION_RESOURCES = "provision-resources";
    public static final String GROUP_CATALOG_METADATA = "catalog-metadata";
    public static final String STEP_REPLACE_MEDIA = "replace-media";
    public static final String STEP_REPLACE_DESCRIPTIONS = "replace-descriptions";
    public static final String STEP_CREATE_PRICING = "create-pricing";
    public static final String STEP_CREATE_INVENTORY = "create-inventory";
    public static final String STEP_APPLY_STATUS = "apply-status";
    public static final String STEP_ASSERT_SALES_CHANNELS = "assert-sales-channels";
    public static final String STEP_ASSERT_PRODUCT_PUBLISHABLE = "assert-product-publishable";
    public static final String STEP_ASSERT_STOCK_PATHS = "assert-stock-paths";
    public static final String STEP_PUBLISH_TARGETS = "publish-targets";

    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String STATUS_DRAFT = "DRAFT";
    private static final String STANDALONE_AUTO_SKU_MARKER = "__STANDALONE__";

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

        ParallelScope<CreateSellableProductInput> preFlightWave = builder
                .parallel(WAVE_PRE_FLIGHT_ASSERTIONS)
                .when(CreateSellableProductWorkflowProvider::shouldPublish);
        preFlightWave
                .step(STEP_ASSERT_SALES_CHANNELS, SharedSellableProductStepDescriptors.ASSERT_PUBLICATION_TARGETS)
                .input(CreateSellableProductWorkflowProvider::toAssertPublicationTargetsRequest);
        preFlightWave
                .step(STEP_ASSERT_STOCK_PATHS, SharedSellableProductStepDescriptors.ASSERT_STOCK_PATHS)
                .input(CreateSellableProductWorkflowProvider::toAssertStockPathsRequest);

        StepRef<CreateProductSetStepResult> createProductRef = builder
                .step(STEP_CREATE_PRODUCT_SET, CreateSellableProductStepDescriptors.CREATE_PRODUCT_SET)
                .input(CreateSellableProductWorkflowProvider::toCreateProductSetRequest);

        ParallelScope<CreateSellableProductInput> provisionWave = builder.parallel(WAVE_PROVISION_RESOURCES);
        SequentialScope<CreateSellableProductInput> catalogMetadataGroup = provisionWave.group(GROUP_CATALOG_METADATA);
        catalogMetadataGroup
                .step(STEP_REPLACE_MEDIA, CreateSellableProductStepDescriptors.REPLACE_MEDIA)
                .when(CreateSellableProductWorkflowProvider::hasMedias)
                .undoneBy(createProductRef)
                .input(ctx -> toReplaceMediaRequest(ctx, createProductRef));
        catalogMetadataGroup
                .step(STEP_REPLACE_DESCRIPTIONS, CreateSellableProductStepDescriptors.REPLACE_DESCRIPTIONS)
                .when(CreateSellableProductWorkflowProvider::hasDescriptions)
                .undoneBy(createProductRef)
                .input(ctx -> toReplaceDescriptionsRequest(ctx, createProductRef));

        StepRef<CreateVariantPriceSetsStepResult> createPricingRef = provisionWave
                .step(STEP_CREATE_PRICING, CreateSellableProductStepDescriptors.CREATE_VARIANT_PRICE_SETS)
                .when(CreateSellableProductWorkflowProvider::hasPricingLines)
                .input(ctx -> toCreatePricingRequest(ctx, createProductRef));

        StepRef<CreateInventoryItemsStepResult> createInventoryRef = provisionWave
                .step(STEP_CREATE_INVENTORY, CreateSellableProductStepDescriptors.CREATE_INVENTORY_ITEMS)
                .when(CreateSellableProductWorkflowProvider::hasInventoryLines)
                .input(ctx -> toCreateInventoryRequest(ctx, createProductRef));

        builder
                .step(STEP_APPLY_STATUS, CreateSellableProductStepDescriptors.APPLY_STATUS)
                .when(CreateSellableProductWorkflowProvider::hasRequestedStatusChange)
                .undoneBy(createProductRef)
                .input(ctx -> toApplyStatusRequest(ctx, createProductRef));

        builder
                .step(STEP_ASSERT_PRODUCT_PUBLISHABLE, SharedSellableProductStepDescriptors.ASSERT_PRODUCT_PUBLISHABLE)
                .when(CreateSellableProductWorkflowProvider::shouldPublish)
                .input(ctx -> toAssertProductPublishableRequest(ctx, createProductRef));

        StepRef<PublishTargetsStepResult> publishTargetsRef = builder
                .step(STEP_PUBLISH_TARGETS, SharedSellableProductStepDescriptors.PUBLISH_TARGETS)
                .when(CreateSellableProductWorkflowProvider::shouldPublish)
                .input(ctx -> toPublishTargetsRequest(ctx, createProductRef));

        return builder.returns(
                CreateSellableProductResult.class,
                ctx -> toWorkflowResult(ctx, createProductRef, createPricingRef, createInventoryRef, publishTargetsRef)
        );
    }

    private static boolean hasMedias(StepContext<CreateSellableProductInput> ctx) {
        CreateSellableProductInput input = ctx.input();
        List<MediaInput> medias = input.medias();
        return medias != null && !medias.isEmpty();
    }

    private static boolean hasDescriptions(StepContext<CreateSellableProductInput> ctx) {
        CreateSellableProductInput input = ctx.input();
        List<DescriptionInput> descriptions = input.descriptions();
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
        List<PublicationLineInput> publicationLines = input.publicationLines();
        return publicationLines != null && !publicationLines.isEmpty();
    }

    private static CreateProductSetStepRequest toCreateProductSetRequest(StepContext<CreateSellableProductInput> ctx) {
        CreateSellableProductInput input = ctx.input();
        CreateSellableProductInput.ProductInput requested = input.product();
        CreateSellableProductInput.ProductInput draftProduct = new CreateSellableProductInput.ProductInput(
                requested.name(),
                requested.categoryId(),
                requested.condition(),
                requested.conditionNote(),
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
        List<MediaInput> medias = List.copyOf(input.medias());
        return new ReplaceMediaStepRequest(input.merchantId(), created.productId(), medias);
    }

    private static ReplaceDescriptionsStepRequest toReplaceDescriptionsRequest(
            StepContext<CreateSellableProductInput> ctx,
            StepRef<CreateProductSetStepResult> createProductRef
    ) {
        CreateSellableProductInput input = ctx.input();
        CreateProductSetStepResult created = ctx.get(createProductRef);
        List<DescriptionInput> descriptions = List.copyOf(input.descriptions());
        return new ReplaceDescriptionsStepRequest(input.merchantId(), created.productId(), descriptions);
    }

    private static CreateVariantPriceSetsStepRequest toCreatePricingRequest(
            StepContext<CreateSellableProductInput> ctx,
            StepRef<CreateProductSetStepResult> createProductRef
    ) {
        CreateSellableProductInput input = ctx.input();
        CreateProductSetStepResult created = ctx.get(createProductRef);
        Map<String, String> variantIdsBySku = VariantSkuResolver.indexVariantIdsBySku(created.variants());
        List<CreateSellableProductInput.PricingLineInput> inputLines = input.pricingLines();
        List<CreateVariantPriceSetsStepRequest.PricingAssignmentLine> mappedLines = new ArrayList<>();
        for (CreateSellableProductInput.PricingLineInput line : inputLines) {
            ResolvedVariant resolved = resolveVariant(created, variantIdsBySku, line.sku());
            List<PriceRuleInput> rules = line.rules();
            List<PriceRuleInput> safeRules = rules == null ? List.of() : List.copyOf(rules);
            CreateVariantPriceSetsStepRequest.PricingAssignmentLine assignmentLine =
                    new CreateVariantPriceSetsStepRequest.PricingAssignmentLine(
                            resolved.variantId(),
                            resolved.sku(),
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
        Map<String, String> variantIdsBySku = VariantSkuResolver.indexVariantIdsBySku(created.variants());
        List<CreateSellableProductInput.InventoryLineInput> inputLines = input.inventoryLines();
        List<CreateInventoryItemsStepRequest.InventoryItemLine> mappedLines = new ArrayList<>();
        for (CreateSellableProductInput.InventoryLineInput line : inputLines) {
            ResolvedVariant resolved = resolveVariant(created, variantIdsBySku, line.sku());
            CreateInventoryItemsStepRequest.InventoryItemLine itemLine =
                    new CreateInventoryItemsStepRequest.InventoryItemLine(
                            resolved.variantId(),
                            resolved.sku(),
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
        Map<String, String> variantIdsBySku = VariantSkuResolver.indexVariantIdsBySku(created.variants());
        List<PublicationLineInput> lines = input.publicationLines();
        List<PublishedTarget> targets = new ArrayList<>();
        for (PublicationLineInput line : lines) {
            ResolvedVariant resolved = resolveVariant(created, variantIdsBySku, line.sku());
            PublishedTarget target = new PublishedTarget(resolved.variantId(), line.salesChannelId());
            targets.add(target);
        }
        List<PublishedTarget> immutableTargets = List.copyOf(targets);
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
        List<ResolvedVariant> variants = created.variants() == null
                ? List.of()
                : List.copyOf(created.variants());

        Optional<CreateVariantPriceSetsStepResult> pricingOpt = ctx.find(createPricingRef);
        List<PricePair> pricePairs = pricingOpt
                .map(CreateVariantPriceSetsStepResult::pricePairs)
                .map(List::copyOf)
                .orElse(List.of());

        Optional<CreateInventoryItemsStepResult> inventoryOpt = ctx.find(createInventoryRef);
        List<String> inventoryItemIds = inventoryOpt
                .map(CreateInventoryItemsStepResult::inventoryItemIds)
                .map(List::copyOf)
                .orElse(List.of());

        Optional<PublishTargetsStepResult> publishOpt = ctx.find(publishTargetsRef);
        List<PublishedTarget> publishedTargets = publishOpt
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

    private static List<String> distinctSalesChannelIds(List<PublicationLineInput> lines) {
        Set<String> channelIds = new LinkedHashSet<>();
        if (lines != null) {
            for (PublicationLineInput line : lines) {
                channelIds.add(line.salesChannelId());
            }
        }
        return List.copyOf(channelIds);
    }

    private static ResolvedVariant resolveVariant(
            CreateProductSetStepResult created,
            Map<String, String> variantIdsBySku,
            String rawSku
    ) {
        if (rawSku == null || rawSku.isBlank()) {
            List<ResolvedVariant> variants = created.variants();
            if (variants != null && variants.size() == 1) {
                return variants.getFirst();
            }
        }
        String trimmedSku = rawSku == null ? null : rawSku.trim();
        String variantId = VariantSkuResolver.requireVariantId(variantIdsBySku, trimmedSku);
        return new ResolvedVariant(variantId, trimmedSku);
    }

    private static List<String> resolveTrackedPublicationSkus(CreateSellableProductInput input) {
        Set<String> unmanagedSkus = new LinkedHashSet<>();
        CreateSellableProductInput.ProductInput product = input.product();
        for (CreateSellableProductInput.VariantInput variant : product.variants()) {
            if (Boolean.FALSE.equals(variant.manageInventory())) {
                String skuKey = (variant.sku() == null || variant.sku().isBlank())
                        ? STANDALONE_AUTO_SKU_MARKER
                        : variant.sku().trim();
                unmanagedSkus.add(skuKey);
            }
        }
        Set<String> trackedSkus = new LinkedHashSet<>();
        List<PublicationLineInput> lines = input.publicationLines();
        if (lines != null) {
            for (PublicationLineInput line : lines) {
                String skuKey = (line.sku() == null || line.sku().isBlank())
                        ? STANDALONE_AUTO_SKU_MARKER
                        : line.sku().trim();
                if (!unmanagedSkus.contains(skuKey)) {
                    trackedSkus.add(skuKey);
                }
            }
        }
        return List.copyOf(trackedSkus);
    }
}
