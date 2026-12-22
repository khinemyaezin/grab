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
import com.grab.service.contract.event.workflow.sellableproduct.create.DeletePriceSetsUndo;
import com.grab.service.contract.event.workflow.sellableproduct.create.DeleteProductUndo;
import com.grab.service.contract.event.workflow.sellableproduct.create.DiscontinueInventoryUndo;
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
import com.grab.service.contract.event.workflow.sellableproduct.shared.VariationInput;
import com.grab.workflow.infrastructure.serialization.JacksonWorkflowPayloadCodec;
import io.workflow.domain.core.exception.WorkflowAuthorizationException;
import io.workflow.domain.core.identity.WorkflowUnit;
import io.workflow.domain.core.status.ExecutionStatus;
import io.workflow.domain.core.status.WorkflowFailureClassification;
import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.core.status.WorkflowSignalOutcome;
import io.workflow.domain.engine.message.WorkflowDispatch;
import io.workflow.domain.engine.message.WorkflowSignal;
import io.workflow.domain.engine.state.WorkflowExecutionState;
import io.workflow.domain.runtime.port.RuntimeSignalResult;
import io.workflow.domain.runtime.port.RuntimeStartResult;
import io.workflow.domain.runtime.port.StartWorkflowCommand;
import io.workflow.domain.testkit.WorkflowTestHarness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CreateSellableProductWorkflowHarnessTest {

    private static final String MERCHANT_ID = "merchant-1";
    private static final String ACTOR_ID = "actor-1";
    private static final Instant NOW = Instant.parse("2026-12-07T00:00:00Z");

    private WorkflowTestHarness harness;
    private CreateSellableProductWorkflowProvider provider;

    @BeforeEach
    void setUp() {
        harness = new WorkflowTestHarness();
        provider = new CreateSellableProductWorkflowProvider();
        harness.registry().register(provider);
    }

    @Test
    void executesAllSixWavesInOrderWithParallelProvisioningAndAssertions() {
        String executionId = "exec-full-1";
        CreateSellableProductInput input = fullActiveInput();
        StartWorkflowCommand startCommand = startCommand(executionId, "idem-full-1", input);
        RuntimeStartResult started = harness.runtime().start(startCommand, NOW);
        WorkflowExecutionState initialState = started.execution().state();
        assertThat(initialState.status()).isEqualTo(ExecutionStatus.RUNNING);

        int cursor = 0;
        List<WorkflowDispatch> wave0 = newDispatches(cursor);
        cursor += wave0.size();
        Set<String> wave0Ops = extractOperations(wave0);
        assertThat(wave0Ops).containsExactlyInAnyOrder(
                SharedSellableProductStepDescriptors.OP_ASSERT_PUBLICATION_TARGETS,
                SharedSellableProductStepDescriptors.OP_ASSERT_STOCK_PATHS
        );
        WorkflowDispatch assertChannels = findByOperation(wave0, SharedSellableProductStepDescriptors.OP_ASSERT_PUBLICATION_TARGETS);
        AssertPublicationTargetsStepRequest assertChannelsReq = (AssertPublicationTargetsStepRequest) assertChannels.input();
        assertThat(assertChannelsReq.salesChannelIds()).containsExactly("ch-1");
        WorkflowDispatch assertStock = findByOperation(wave0, SharedSellableProductStepDescriptors.OP_ASSERT_STOCK_PATHS);
        AssertStockPathsStepRequest assertStockReq = (AssertStockPathsStepRequest) assertStock.input();
        assertThat(assertStockReq.salesChannelIds()).containsExactly("ch-1");
        assertThat(assertStockReq.trackedSkus()).containsExactly("SKU-1");
        succeed(executionId, assertChannels, WorkflowUnit.INSTANCE);
        succeed(executionId, assertStock, WorkflowUnit.INSTANCE);

        List<WorkflowDispatch> wave1 = newDispatches(cursor);
        cursor += wave1.size();
        assertThat(wave1).hasSize(1);
        WorkflowDispatch createProductDispatch = wave1.get(0);
        assertThat(createProductDispatch.operation()).isEqualTo(CreateSellableProductStepDescriptors.OP_CREATE_PRODUCT_SET);
        CreateProductSetStepRequest createReq = (CreateProductSetStepRequest) createProductDispatch.input();
        assertThat(createReq.product().status()).isEqualTo("DRAFT");

        CreateProductSetStepResult createdResult = new CreateProductSetStepResult(
                "prod-100",
                List.of(new ResolvedVariant("var-100", "SKU-1"))
        );
        succeed(executionId, createProductDispatch, createdResult);

        List<WorkflowDispatch> wave2 = newDispatches(cursor);
        cursor += wave2.size();
        Set<String> wave2Ops = extractOperations(wave2);
        assertThat(wave2Ops).containsExactlyInAnyOrder(
                CreateSellableProductStepDescriptors.OP_REPLACE_MEDIA,
                CreateSellableProductStepDescriptors.OP_CREATE_VARIANT_PRICE_SETS,
                CreateSellableProductStepDescriptors.OP_CREATE_INVENTORY_ITEMS
        );

        WorkflowDispatch mediaDispatch = findByOperation(wave2, CreateSellableProductStepDescriptors.OP_REPLACE_MEDIA);
        ReplaceMediaStepRequest mediaReq = (ReplaceMediaStepRequest) mediaDispatch.input();
        assertThat(mediaReq.productId()).isEqualTo("prod-100");
        succeed(executionId, mediaDispatch, WorkflowUnit.INSTANCE);

        List<WorkflowDispatch> afterMedia = newDispatches(cursor);
        cursor += afterMedia.size();
        assertThat(afterMedia).hasSize(1);
        WorkflowDispatch descDispatch = afterMedia.get(0);
        assertThat(descDispatch.operation()).isEqualTo(CreateSellableProductStepDescriptors.OP_REPLACE_DESCRIPTIONS);
        ReplaceDescriptionsStepRequest descReq = (ReplaceDescriptionsStepRequest) descDispatch.input();
        assertThat(descReq.productId()).isEqualTo("prod-100");
        succeed(executionId, descDispatch, WorkflowUnit.INSTANCE);

        WorkflowDispatch pricingDispatch = findByOperation(wave2, CreateSellableProductStepDescriptors.OP_CREATE_VARIANT_PRICE_SETS);
        CreateVariantPriceSetsStepRequest pricingReq = (CreateVariantPriceSetsStepRequest) pricingDispatch.input();
        assertThat(pricingReq.lines()).hasSize(1);
        assertThat(pricingReq.lines().get(0).variantId()).isEqualTo("var-100");
        CreateVariantPriceSetsStepResult pricingRes = new CreateVariantPriceSetsStepResult(
                List.of(new PricePair("var-100", "SKU-1", "ps-100"))
        );
        succeed(executionId, pricingDispatch, pricingRes);

        WorkflowDispatch inventoryDispatch = findByOperation(wave2, CreateSellableProductStepDescriptors.OP_CREATE_INVENTORY_ITEMS);
        CreateInventoryItemsStepRequest invReq = (CreateInventoryItemsStepRequest) inventoryDispatch.input();
        assertThat(invReq.lines()).hasSize(1);
        assertThat(invReq.lines().get(0).variantId()).isEqualTo("var-100");
        CreateInventoryItemsStepResult invRes = new CreateInventoryItemsStepResult(List.of("inv-100"));
        succeed(executionId, inventoryDispatch, invRes);

        List<WorkflowDispatch> wave3 = newDispatches(cursor);
        cursor += wave3.size();
        assertThat(wave3).hasSize(1);
        WorkflowDispatch statusDispatch = wave3.get(0);
        assertThat(statusDispatch.operation()).isEqualTo(CreateSellableProductStepDescriptors.OP_APPLY_STATUS);
        ApplyStatusStepRequest statusReq = (ApplyStatusStepRequest) statusDispatch.input();
        assertThat(statusReq.status()).isEqualTo("ACTIVE");
        succeed(executionId, statusDispatch, WorkflowUnit.INSTANCE);

        List<WorkflowDispatch> wave4 = newDispatches(cursor);
        cursor += wave4.size();
        assertThat(wave4).hasSize(1);
        WorkflowDispatch assertPublishable = wave4.get(0);
        assertThat(assertPublishable.operation()).isEqualTo(SharedSellableProductStepDescriptors.OP_ASSERT_PRODUCT_PUBLISHABLE);
        AssertProductPublishableStepRequest assertPubReq = (AssertProductPublishableStepRequest) assertPublishable.input();
        assertThat(assertPubReq.productId()).isEqualTo("prod-100");
        succeed(executionId, assertPublishable, WorkflowUnit.INSTANCE);

        List<WorkflowDispatch> wave5 = newDispatches(cursor);
        cursor += wave5.size();
        assertThat(wave5).hasSize(1);
        WorkflowDispatch publishDispatch = wave5.get(0);
        assertThat(publishDispatch.operation()).isEqualTo(SharedSellableProductStepDescriptors.OP_PUBLISH_TARGETS);
        PublishTargetsStepRequest publishReq = (PublishTargetsStepRequest) publishDispatch.input();
        assertThat(publishReq.targets()).containsExactly(new PublishedTarget("var-100", "ch-1"));

        PublishTargetsStepResult publishRes = new PublishTargetsStepResult(
                List.of(new PublishedTarget("var-100", "ch-1"))
        );
        RuntimeSignalResult finalSignal = succeed(executionId, publishDispatch, publishRes);
        assertThat(finalSignal.status()).isEqualTo(ExecutionStatus.COMPLETED);
        WorkflowExecutionState finalState = loadState(executionId);
        assertThat(finalState.status()).isEqualTo(ExecutionStatus.COMPLETED);

        CreateSellableProductResult result = (CreateSellableProductResult) finalState.result();
        assertThat(result.productId()).isEqualTo("prod-100");
        assertThat(result.variants()).containsExactly(new ResolvedVariant("var-100", "SKU-1"));
        assertThat(result.pricePairs()).containsExactly(new PricePair("var-100", "SKU-1", "ps-100"));
        assertThat(result.inventoryItemIds()).containsExactly("inv-100");
        assertThat(result.publishedTargets()).containsExactly(new PublishedTarget("var-100", "ch-1"));
    }

    @Test
    void silentlySkipsOptionalBranchesAndPublicationWhenStatusIsDraft() {
        CreateSellableProductInput input = new CreateSellableProductInput(
                MERCHANT_ID,
                ACTOR_ID,
                new CreateSellableProductInput.ProductInput(
                        "Draft Shirt",
                        "cat-1",
                        "NEW",
                        null,
                        "draft-shirt",
                        "DRAFT",
                        List.of(new CreateSellableProductInput.VariantInput("SKU-DRAFT", null, List.of(), true))
                ),
                List.of(),
                List.of(),
                List.of(),
                List.of(new PublicationLineInput("SKU-DRAFT", "ch-1")),
                List.of(),
                List.of()
        );
        String executionId = "exec-draft-1";
        StartWorkflowCommand startCommand = startCommand(executionId, "idem-draft-1", input);
        harness.runtime().start(startCommand, NOW);

        List<WorkflowDispatch> wave1 = newDispatches(0);
        assertThat(wave1).hasSize(1);
        CreateProductSetStepResult createdResult = new CreateProductSetStepResult(
                "prod-draft",
                List.of(new ResolvedVariant("var-draft", "SKU-DRAFT"))
        );
        RuntimeSignalResult completed = succeed(executionId, wave1.get(0), createdResult);
        assertThat(completed.status()).isEqualTo(ExecutionStatus.COMPLETED);

        WorkflowExecutionState state = loadState(executionId);
        assertThat(state.status()).isEqualTo(ExecutionStatus.COMPLETED);
        assertThat(harness.infrastructure().publishedDispatches()).hasSize(1);
        CreateSellableProductResult result = (CreateSellableProductResult) state.result();
        assertThat(result.productId()).isEqualTo("prod-draft");
        assertThat(result.pricePairs()).isEmpty();
        assertThat(result.inventoryItemIds()).isEmpty();
        assertThat(result.publishedTargets()).isEmpty();
    }

    @Test
    void compensatesParallelWaveThenParentWhenAssertionFails() {
        String executionId = "exec-comp-1";
        CreateSellableProductInput input = fullActiveInput();
        StartWorkflowCommand startCommand = startCommand(executionId, "idem-comp-1", input);
        harness.runtime().start(startCommand, NOW);

        int cursor = 0;
        List<WorkflowDispatch> wave0 = newDispatches(cursor);
        cursor += wave0.size();
        succeed(executionId, findByOperation(wave0, SharedSellableProductStepDescriptors.OP_ASSERT_PUBLICATION_TARGETS), WorkflowUnit.INSTANCE);
        succeed(executionId, findByOperation(wave0, SharedSellableProductStepDescriptors.OP_ASSERT_STOCK_PATHS), WorkflowUnit.INSTANCE);

        List<WorkflowDispatch> wave1 = newDispatches(cursor);
        cursor += wave1.size();
        succeed(executionId, wave1.get(0), new CreateProductSetStepResult(
                "prod-200",
                List.of(new ResolvedVariant("var-200", "SKU-1"))
        ));

        List<WorkflowDispatch> wave2 = newDispatches(cursor);
        cursor += wave2.size();
        succeed(executionId, findByOperation(wave2, CreateSellableProductStepDescriptors.OP_REPLACE_MEDIA), WorkflowUnit.INSTANCE);
        List<WorkflowDispatch> descWave = newDispatches(cursor);
        cursor += descWave.size();
        succeed(executionId, descWave.get(0), WorkflowUnit.INSTANCE);
        succeed(
                executionId,
                findByOperation(wave2, CreateSellableProductStepDescriptors.OP_CREATE_VARIANT_PRICE_SETS),
                new CreateVariantPriceSetsStepResult(List.of(
                        new PricePair("var-200", "SKU-1", "ps-200")
                ))
        );
        succeed(
                executionId,
                findByOperation(wave2, CreateSellableProductStepDescriptors.OP_CREATE_INVENTORY_ITEMS),
                new CreateInventoryItemsStepResult(List.of("inv-200"))
        );

        List<WorkflowDispatch> wave3 = newDispatches(cursor);
        cursor += wave3.size();
        succeed(executionId, wave3.get(0), WorkflowUnit.INSTANCE);

        List<WorkflowDispatch> wave4 = newDispatches(cursor);
        cursor += wave4.size();
        assertThat(wave4).hasSize(1);
        WorkflowDispatch assertPublishable = wave4.get(0);
        assertThat(assertPublishable.operation()).isEqualTo(SharedSellableProductStepDescriptors.OP_ASSERT_PRODUCT_PUBLISHABLE);

        RuntimeSignalResult failedSignal = failNonRetryable(
                executionId,
                assertPublishable,
                "catalog.product_not_publishable",
                "Product is not publishable"
        );
        assertThat(failedSignal.status()).isEqualTo(ExecutionStatus.COMPENSATING);

        List<WorkflowDispatch> compWave1 = newDispatches(cursor);
        cursor += compWave1.size();
        Set<String> compWave1Ops = extractOperations(compWave1);
        assertThat(compWave1Ops).containsExactlyInAnyOrder(
                CreateSellableProductStepDescriptors.OP_DELETE_PRICE_SETS,
                CreateSellableProductStepDescriptors.OP_DISCONTINUE_INVENTORY_ITEMS
        );

        WorkflowDispatch deletePrices = findByOperation(compWave1, CreateSellableProductStepDescriptors.OP_DELETE_PRICE_SETS);
        DeletePriceSetsUndo priceUndo = (DeletePriceSetsUndo) deletePrices.input();
        assertThat(priceUndo.priceSetIds()).containsExactly("ps-200");
        succeed(executionId, deletePrices, WorkflowUnit.INSTANCE);

        WorkflowDispatch discontinueInv = findByOperation(compWave1, CreateSellableProductStepDescriptors.OP_DISCONTINUE_INVENTORY_ITEMS);
        DiscontinueInventoryUndo invUndo = (DiscontinueInventoryUndo) discontinueInv.input();
        assertThat(invUndo.inventoryItemIds()).containsExactly("inv-200");
        succeed(executionId, discontinueInv, WorkflowUnit.INSTANCE);

        List<WorkflowDispatch> compWave2 = newDispatches(cursor);
        assertThat(compWave2).hasSize(1);
        WorkflowDispatch deleteProduct = compWave2.get(0);
        assertThat(deleteProduct.operation()).isEqualTo(CreateSellableProductStepDescriptors.OP_DELETE_PRODUCT);
        assertThat(deleteProduct.phase()).isEqualTo(WorkflowPhase.COMPENSATION);
        DeleteProductUndo productUndo = (DeleteProductUndo) deleteProduct.input();
        assertThat(productUndo.productId()).isEqualTo("prod-200");

        RuntimeSignalResult compensated = succeed(executionId, deleteProduct, WorkflowUnit.INSTANCE);
        assertThat(compensated.status()).isEqualTo(ExecutionStatus.COMPENSATED);
    }

    @Test
    void failsFastInWave0WhenPreFlightAssertionFailsWithoutMutatingAnything() {
        String executionId = "exec-wave0-fail-1";
        CreateSellableProductInput input = fullActiveInput();
        StartWorkflowCommand startCommand = startCommand(executionId, "idem-wave0-fail-1", input);
        harness.runtime().start(startCommand, NOW);

        List<WorkflowDispatch> wave0 = newDispatches(0);
        assertThat(wave0).hasSize(2);
        WorkflowDispatch assertChannels = findByOperation(wave0, SharedSellableProductStepDescriptors.OP_ASSERT_PUBLICATION_TARGETS);
        WorkflowDispatch assertStock = findByOperation(wave0, SharedSellableProductStepDescriptors.OP_ASSERT_STOCK_PATHS);

        RuntimeSignalResult failed = failNonRetryable(
                executionId,
                assertStock,
                "inventory.missing_stock_path",
                "Missing channel stock path"
        );
        assertThat(failed.status()).isEqualTo(ExecutionStatus.COMPENSATING);
        assertThat(newDispatches(2)).isEmpty();

        RuntimeSignalResult completedComp = succeed(executionId, assertChannels, WorkflowUnit.INSTANCE);
        assertThat(completedComp.status()).isEqualTo(ExecutionStatus.COMPENSATED);
        assertThat(harness.infrastructure().publishedDispatches()).hasSize(2);
    }

    @Test
    void excludesUnmanagedVariantsFromWave0TrackedSkus() {
        String executionId = "exec-wave0-unmanaged-1";
        CreateSellableProductInput input = new CreateSellableProductInput(
                MERCHANT_ID,
                ACTOR_ID,
                new CreateSellableProductInput.ProductInput(
                        "Digital Course",
                        "cat-1",
                        "NEW",
                        null,
                        "digital-course",
                        "ACTIVE",
                        List.of(new CreateSellableProductInput.VariantInput("SKU-DIG", null, List.of(), false))
                ),
                List.of(),
                List.of(),
                List.of(),
                List.of(new PublicationLineInput("SKU-DIG", "ch-1")),
                List.of(),
                List.of()
        );
        StartWorkflowCommand startCommand = startCommand(executionId, "idem-wave0-unmanaged-1", input);
        harness.runtime().start(startCommand, NOW);

        List<WorkflowDispatch> wave0 = newDispatches(0);
        WorkflowDispatch assertStock = findByOperation(wave0, SharedSellableProductStepDescriptors.OP_ASSERT_STOCK_PATHS);
        AssertStockPathsStepRequest stockReq = (AssertStockPathsStepRequest) assertStock.input();
        assertThat(stockReq.trackedSkus()).isEmpty();
    }

    @Test
    void compensatesOnlySucceededBranchWhenWave2PartiallyFails() {
        String executionId = "exec-wave2-fail-1";
        CreateSellableProductInput input = fullActiveInput();
        StartWorkflowCommand startCommand = startCommand(executionId, "idem-wave2-fail-1", input);
        harness.runtime().start(startCommand, NOW);

        int cursor = 0;
        List<WorkflowDispatch> wave0 = newDispatches(cursor);
        cursor += wave0.size();
        succeed(executionId, findByOperation(wave0, SharedSellableProductStepDescriptors.OP_ASSERT_PUBLICATION_TARGETS), WorkflowUnit.INSTANCE);
        succeed(executionId, findByOperation(wave0, SharedSellableProductStepDescriptors.OP_ASSERT_STOCK_PATHS), WorkflowUnit.INSTANCE);

        List<WorkflowDispatch> wave1 = newDispatches(cursor);
        cursor += wave1.size();
        succeed(executionId, wave1.get(0), new CreateProductSetStepResult(
                "prod-300",
                List.of(new ResolvedVariant("var-300", "SKU-1"))
        ));

        List<WorkflowDispatch> wave2 = newDispatches(cursor);
        cursor += wave2.size();
        WorkflowDispatch mediaDispatch = findByOperation(wave2, CreateSellableProductStepDescriptors.OP_REPLACE_MEDIA);
        WorkflowDispatch pricingDispatch = findByOperation(wave2, CreateSellableProductStepDescriptors.OP_CREATE_VARIANT_PRICE_SETS);
        WorkflowDispatch inventoryDispatch = findByOperation(wave2, CreateSellableProductStepDescriptors.OP_CREATE_INVENTORY_ITEMS);

        succeed(executionId, inventoryDispatch, new CreateInventoryItemsStepResult(List.of("inv-300")));
        RuntimeSignalResult pricingFailed = failNonRetryable(
                executionId,
                pricingDispatch,
                "pricing.invalid_currency",
                "Unsupported currency"
        );
        assertThat(pricingFailed.status()).isEqualTo(ExecutionStatus.COMPENSATING);
        assertThat(newDispatches(cursor)).isEmpty();

        succeed(executionId, mediaDispatch, WorkflowUnit.INSTANCE);

        List<WorkflowDispatch> compWave1 = newDispatches(cursor);
        cursor += compWave1.size();
        assertThat(compWave1).hasSize(1);
        WorkflowDispatch discontinueInv = compWave1.get(0);
        assertThat(discontinueInv.operation()).isEqualTo(CreateSellableProductStepDescriptors.OP_DISCONTINUE_INVENTORY_ITEMS);
        succeed(executionId, discontinueInv, WorkflowUnit.INSTANCE);

        List<WorkflowDispatch> compWave2 = newDispatches(cursor);
        assertThat(compWave2).hasSize(1);
        WorkflowDispatch deleteProduct = compWave2.get(0);
        assertThat(deleteProduct.operation()).isEqualTo(CreateSellableProductStepDescriptors.OP_DELETE_PRODUCT);
        RuntimeSignalResult compensated = succeed(executionId, deleteProduct, WorkflowUnit.INSTANCE);
        assertThat(compensated.status()).isEqualTo(ExecutionStatus.COMPENSATED);
    }

    @Test
    void validatesScopeSkuIntegrityAndInventoryPolicyAtStart() {
        CreateSellableProductInput valid = fullActiveInput();
        assertThatThrownBy(() -> provider.validateStart("other-merchant", valid))
                .isInstanceOf(WorkflowAuthorizationException.class);

        CreateSellableProductInput blankSku = new CreateSellableProductInput(
                MERCHANT_ID,
                ACTOR_ID,
                new CreateSellableProductInput.ProductInput(
                        "Shirt",
                        "cat-1",
                        "NEW",
                        null,
                        "shirt",
                        "DRAFT",
                        List.of(new CreateSellableProductInput.VariantInput(" ", null, List.of(), true))
                ),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of()
        );
        assertThatThrownBy(() -> provider.validateStart(MERCHANT_ID, blankSku))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("sku");
    }

    @Test
    void executesStandaloneAutoSkuHappyPathUsingCatalogGeneratedSku() {
        String executionId = "exec-auto-sku-1";
        CreateSellableProductInput input = new CreateSellableProductInput(
                MERCHANT_ID,
                ACTOR_ID,
                new CreateSellableProductInput.ProductInput(
                        "Vintage Jacket",
                        "cat-open",
                        "USED",
                        "Minor cuff wear",
                        null,
                        "ACTIVE",
                        List.of(new CreateSellableProductInput.VariantInput(null, "012345678905", List.of(), true))
                ),
                List.of(),
                List.of(new CreateSellableProductInput.PricingLineInput(
                        null, "Vintage Jacket", "USD", new BigDecimal("49.00"), 1, null, List.of()
                )),
                List.of(new CreateSellableProductInput.InventoryLineInput(
                        null, "loc-home", 1, 0, 0, 0, null
                )),
                List.of(new PublicationLineInput(null, "sc-web")),
                List.of(new MediaInput(null, "staged/jacket.jpg", "image/jpeg", 0)),
                List.of(new DescriptionInput(null, "default", "Vintage Jacket", "Minor cuff wear"))
        );

        StartWorkflowCommand startCommand = startCommand(executionId, "idem-auto-sku-1", input);
        harness.runtime().start(startCommand, NOW);

        int cursor = 0;
        List<WorkflowDispatch> wave0 = newDispatches(cursor);
        cursor += wave0.size();
        WorkflowDispatch assertStock = findByOperation(wave0, SharedSellableProductStepDescriptors.OP_ASSERT_STOCK_PATHS);
        assertThat(((AssertStockPathsStepRequest) assertStock.input()).trackedSkus()).isNotEmpty();
        succeed(executionId, findByOperation(wave0, SharedSellableProductStepDescriptors.OP_ASSERT_PUBLICATION_TARGETS), WorkflowUnit.INSTANCE);
        succeed(executionId, assertStock, WorkflowUnit.INSTANCE);

        List<WorkflowDispatch> wave1 = newDispatches(cursor);
        cursor += wave1.size();
        succeed(executionId, wave1.get(0), new CreateProductSetStepResult(
                "prod-auto",
                List.of(new ResolvedVariant("var-auto", "VNTG-0001"))
        ));

        List<WorkflowDispatch> wave2 = newDispatches(cursor);
        cursor += wave2.size();
        WorkflowDispatch pricingDispatch = findByOperation(wave2, CreateSellableProductStepDescriptors.OP_CREATE_VARIANT_PRICE_SETS);
        WorkflowDispatch inventoryDispatch = findByOperation(wave2, CreateSellableProductStepDescriptors.OP_CREATE_INVENTORY_ITEMS);
        WorkflowDispatch mediaDispatch = findByOperation(wave2, CreateSellableProductStepDescriptors.OP_REPLACE_MEDIA);

        CreateVariantPriceSetsStepRequest pricingReq = (CreateVariantPriceSetsStepRequest) pricingDispatch.input();
        assertThat(pricingReq.lines().getFirst().variantId()).isEqualTo("var-auto");
        assertThat(pricingReq.lines().getFirst().sku()).isEqualTo("VNTG-0001");

        CreateInventoryItemsStepRequest invReq = (CreateInventoryItemsStepRequest) inventoryDispatch.input();
        assertThat(invReq.lines().getFirst().variantId()).isEqualTo("var-auto");
        assertThat(invReq.lines().getFirst().sku()).isEqualTo("VNTG-0001");

        succeed(executionId, mediaDispatch, WorkflowUnit.INSTANCE);
        succeed(executionId, pricingDispatch, new CreateVariantPriceSetsStepResult(
                List.of(new PricePair("var-auto", "VNTG-0001", "ps-auto"))
        ));
        succeed(executionId, inventoryDispatch, new CreateInventoryItemsStepResult(List.of("inv-auto")));

        List<WorkflowDispatch> wave2b = newDispatches(cursor);
        cursor += wave2b.size();
        succeed(executionId, findByOperation(wave2b, CreateSellableProductStepDescriptors.OP_REPLACE_DESCRIPTIONS), WorkflowUnit.INSTANCE);

        List<WorkflowDispatch> wave3 = newDispatches(cursor);
        cursor += wave3.size();
        succeed(executionId, findByOperation(wave3, CreateSellableProductStepDescriptors.OP_APPLY_STATUS), WorkflowUnit.INSTANCE);

        List<WorkflowDispatch> wave4 = newDispatches(cursor);
        cursor += wave4.size();
        succeed(executionId, findByOperation(wave4, SharedSellableProductStepDescriptors.OP_ASSERT_PRODUCT_PUBLISHABLE), WorkflowUnit.INSTANCE);

        List<WorkflowDispatch> wave5 = newDispatches(cursor);
        WorkflowDispatch publishDispatch = findByOperation(wave5, SharedSellableProductStepDescriptors.OP_PUBLISH_TARGETS);
        PublishTargetsStepRequest pubReq = (PublishTargetsStepRequest) publishDispatch.input();
        assertThat(pubReq.targets()).containsExactly(new PublishedTarget("var-auto", "sc-web"));
        RuntimeSignalResult done = succeed(executionId, publishDispatch, new PublishTargetsStepResult(pubReq.targets()));
        assertThat(done.status()).isEqualTo(ExecutionStatus.COMPLETED);
    }

    @Test
    void validatesUnknownSkuUnmanagedInventoryAndBatchLimits() {
        CreateSellableProductInput valid = fullActiveInput();

        CreateSellableProductInput unknownPricingSku = new CreateSellableProductInput(
                MERCHANT_ID,
                ACTOR_ID,
                valid.product(),
                valid.variantTypes(),
                List.of(new CreateSellableProductInput.PricingLineInput(
                        "SKU-MISSING", "Base", "USD", BigDecimal.TEN, null, null, List.of()
                )),
                List.of(),
                List.of(),
                List.of(),
                List.of()
        );
        assertThatThrownBy(() -> provider.validateStart(MERCHANT_ID, unknownPricingSku))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("unknown variant SKU");

        CreateSellableProductInput unmanagedInventory = new CreateSellableProductInput(
                MERCHANT_ID,
                ACTOR_ID,
                new CreateSellableProductInput.ProductInput(
                        "Digital",
                        "cat-1",
                        "NEW",
                        null,
                        "digital",
                        "ACTIVE",
                        List.of(new CreateSellableProductInput.VariantInput("SKU-DIG", null, List.of(), false))
                ),
                List.of(),
                List.of(),
                List.of(new CreateSellableProductInput.InventoryLineInput(
                        "SKU-DIG", "loc-1", 5, null, null, null, null
                )),
                List.of(),
                List.of(),
                List.of()
        );
        assertThatThrownBy(() -> provider.validateStart(MERCHANT_ID, unmanagedInventory))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("unmanaged variant SKU");

        List<CreateSellableProductInput.PricingLineInput> oversized = new ArrayList<>();
        for (int index = 0; index <= CreateSellableProductValidator.MAX_BATCH_SIZE; index++) {
            oversized.add(new CreateSellableProductInput.PricingLineInput(
                    "SKU-1", "Line " + index, "USD", BigDecimal.ONE, null, null, List.of()
            ));
        }
        CreateSellableProductInput tooManyPrices = new CreateSellableProductInput(
                MERCHANT_ID,
                ACTOR_ID,
                valid.product(),
                valid.variantTypes(),
                oversized,
                List.of(),
                List.of(),
                List.of(),
                List.of()
        );
        assertThatThrownBy(() -> provider.validateStart(MERCHANT_ID, tooManyPrices))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("max batch size");
    }

    @Test
    void roundTripsInputAndResultThroughWorkflowPayloadCodec() {
        JacksonWorkflowPayloadCodec codec = new JacksonWorkflowPayloadCodec();
        CreateSellableProductInput input = fullActiveInput();
        String inputJson = codec.writeTyped(input);
        CreateSellableProductInput restoredInput = codec.readTyped(inputJson, CreateSellableProductInput.class);
        assertThat(restoredInput).isEqualTo(input);

        CreateSellableProductResult result = new CreateSellableProductResult(
                "prod-1",
                List.of(new ResolvedVariant("var-1", "SKU-1")),
                List.of(new PricePair("var-1", "SKU-1", "ps-1")),
                List.of("inv-1"),
                List.of(new PublishedTarget("var-1", "ch-1"))
        );
        String resultJson = codec.writeTyped(result);
        CreateSellableProductResult restoredResult = codec.readTyped(resultJson, CreateSellableProductResult.class);
        assertThat(restoredResult).isEqualTo(result);
    }

    private StartWorkflowCommand startCommand(String executionId, String idempotencyKey, CreateSellableProductInput input) {
        return new StartWorkflowCommand(
                CreateSellableProductStepDescriptors.WORKFLOW_NAME,
                CreateSellableProductStepDescriptors.WORKFLOW_VERSION,
                1,
                MERCHANT_ID,
                idempotencyKey,
                input,
                executionId
        );
    }

    private List<WorkflowDispatch> newDispatches(int fromIndex) {
        List<WorkflowDispatch> all = harness.infrastructure().publishedDispatches();
        return List.copyOf(all.subList(fromIndex, all.size()));
    }

    private Set<String> extractOperations(List<WorkflowDispatch> dispatches) {
        List<String> ops = new ArrayList<>();
        for (WorkflowDispatch dispatch : dispatches) {
            ops.add(dispatch.operation());
        }
        return Set.copyOf(ops);
    }

    private WorkflowDispatch findByOperation(List<WorkflowDispatch> dispatches, String operation) {
        for (WorkflowDispatch dispatch : dispatches) {
            if (dispatch.operation().equals(operation)) {
                return dispatch;
            }
        }
        throw new AssertionError("Expected dispatch for operation " + operation);
    }

    private WorkflowExecutionState loadState(String executionId) {
        return harness.executionStore().find(executionId, provider.definition()).orElseThrow().state();
    }

    private RuntimeSignalResult succeed(String executionId, WorkflowDispatch dispatch, Object payload) {
        String messageId = UUID.randomUUID().toString();
        WorkflowSignal signal = new WorkflowSignal(
                messageId,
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
        return harness.runtime().accept(MERCHANT_ID, signal, NOW);
    }

    private RuntimeSignalResult failNonRetryable(
            String executionId,
            WorkflowDispatch dispatch,
            String errorCode,
            String errorMessage
    ) {
        String messageId = UUID.randomUUID().toString();
        WorkflowSignal signal = new WorkflowSignal(
                messageId,
                executionId,
                dispatch.nodeId(),
                dispatch.logicalOperationId(),
                dispatch.attemptId(),
                dispatch.attempt(),
                dispatch.phase(),
                WorkflowSignalOutcome.FAILED,
                null,
                WorkflowFailureClassification.NON_RETRYABLE,
                errorCode,
                errorMessage,
                dispatch.payloadVersion(),
                NOW
        );
        return harness.runtime().accept(MERCHANT_ID, signal, NOW);
    }

    private static CreateSellableProductInput fullActiveInput() {
        return new CreateSellableProductInput(
                MERCHANT_ID,
                ACTOR_ID,
                new CreateSellableProductInput.ProductInput(
                        "Classic Tee",
                        "cat-1",
                        "NEW",
                        null,
                        "classic-tee",
                        "ACTIVE",
                        List.of(new CreateSellableProductInput.VariantInput(
                                "SKU-1",
                                null,
                                List.of(new VariationInput("type-size", "opt-m")),
                                true
                        ))
                ),
                List.of(new CreateSellableProductInput.VariantTypeInput(
                        "type-size",
                        List.of(new CreateSellableProductInput.VariantOptionInput("opt-m"))
                )),
                List.of(new CreateSellableProductInput.PricingLineInput(
                        "SKU-1",
                        "Default",
                        "USD",
                        new BigDecimal("19.99"),
                        1,
                        10,
                        List.of(new PriceRuleInput("region", "US", "EQ", 1))
                )),
                List.of(new CreateSellableProductInput.InventoryLineInput(
                        "SKU-1",
                        "loc-1",
                        50,
                        5,
                        10,
                        20,
                        100
                )),
                List.of(new PublicationLineInput("SKU-1", "ch-1")),
                List.of(new MediaInput(null, "media/tee.jpg", "image/jpeg", 0)),
                List.of(new DescriptionInput(null, "overview", "Overview", "Soft cotton tee"))
        );
    }
}
