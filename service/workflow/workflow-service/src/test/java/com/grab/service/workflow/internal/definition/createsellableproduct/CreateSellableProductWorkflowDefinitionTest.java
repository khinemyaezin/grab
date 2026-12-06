package com.grab.service.workflow.internal.definition.createsellableproduct;

import com.grab.framework.id.Id;
import com.grab.framework.id.impl.CommonId;
import com.grab.framework.workflow.ExecutionStatus;
import com.grab.framework.workflow.NodeExecutionStatus;
import com.grab.framework.workflow.TaskCompensationMode;
import com.grab.framework.workflow.TaskEffect;
import com.grab.framework.workflow.TaskNode;
import com.grab.framework.workflow.WorkflowDefinition;
import com.grab.framework.workflow.WorkflowDefinitionProvider;
import com.grab.framework.workflow.WorkflowDefinitionRegistry;
import com.grab.framework.workflow.WorkflowDiagram;
import com.grab.framework.workflow.WorkflowDispatch;
import com.grab.framework.workflow.WorkflowExecutionState;
import com.grab.framework.workflow.WorkflowFailureClassification;
import com.grab.framework.workflow.WorkflowFingerprint;
import com.grab.framework.workflow.WorkflowNode;
import com.grab.framework.workflow.WorkflowPayloadCodec;
import com.grab.framework.workflow.WorkflowPhase;
import com.grab.framework.workflow.WorkflowSignal;
import com.grab.framework.workflow.WorkflowSignalOutcome;
import com.grab.framework.workflow.WorkflowTransition;
import com.grab.framework.workflow.WorkflowTransitionEngine;
import com.grab.framework.workflow.WorkflowUnit;
import com.grab.service.contract.event.channel.saleschannel.SalesChannelSteps;
import com.grab.service.contract.event.channel.saleschannel.SalesChannelWorkflowPayloads;
import com.grab.service.contract.event.merchandising.catalog.CatalogSteps;
import com.grab.service.contract.event.merchandising.catalog.CatalogWorkflowPayloads;
import com.grab.service.contract.event.merchandising.inventory.InventorySteps;
import com.grab.service.contract.event.merchandising.inventory.InventoryWorkflowPayloads;
import com.grab.service.contract.event.merchandising.pricing.PricingSteps;
import com.grab.service.contract.event.merchandising.pricing.PricingWorkflowPayloads;
import com.grab.service.workflow.internal.config.WorkflowConfiguration;
import com.grab.workflow.infrastructure.serialization.JacksonWorkflowFingerprint;
import com.grab.workflow.infrastructure.serialization.JacksonWorkflowPayloadCodec;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CreateSellableProductWorkflowDefinitionTest {

    private static final Instant FIXED_TIME = Instant.parse("2026-12-06T00:00:00Z");
    private static final String DIAGRAM_START = "<!-- workflow-diagram:start -->\n```mermaid\n";
    private static final String DIAGRAM_END = "```\n<!-- workflow-diagram:end -->";

    private final CreateSellableProductWorkflowProvider provider = new CreateSellableProductWorkflowProvider();
    private final WorkflowPayloadCodec codec = new JacksonWorkflowPayloadCodec();
    private final WorkflowFingerprint fingerprint = new JacksonWorkflowFingerprint();

    @Test
    void registersCleanSixteenNodeGraphWithValidCodecEffectsAndCompensationModes() {
        WorkflowConfiguration configuration = new WorkflowConfiguration();
        ObjectProvider<WorkflowDefinitionProvider<?, ?>> objectProvider = providerOf(provider);

        WorkflowDefinitionRegistry registry = configuration.workflowDefinitionRegistry(objectProvider, codec);
        WorkflowDefinition<?, ?> registered = registry.require(
                CreateSellableProductWorkflowNames.WORKFLOW_NAME,
                CreateSellableProductWorkflowNames.DEFINITION_VERSION
        );

        assertThat(registered.identity()).isEqualTo(CreateSellableProductWorkflowNames.IDENTITY);
        assertThat(registered.nodes().size()).isEqualTo(16);

        assertTask(registered, "create-product", TaskEffect.MUTATING, TaskCompensationMode.COMPENSATED);
        assertTask(registered, "replace-medias", TaskEffect.MUTATING, TaskCompensationMode.SUBSUMED_BY_PARENT);
        assertTask(registered, "replace-descriptions", TaskEffect.MUTATING, TaskCompensationMode.SUBSUMED_BY_PARENT);
        assertTask(registered, "create-variant-prices", TaskEffect.MUTATING, TaskCompensationMode.COMPENSATED);
        assertTask(registered, "create-inventory-items", TaskEffect.MUTATING, TaskCompensationMode.COMPENSATED);
        assertTask(registered, "apply-status", TaskEffect.MUTATING, TaskCompensationMode.SUBSUMED_BY_PARENT);
        assertTask(registered, "assert-channel", TaskEffect.READ_ONLY, TaskCompensationMode.READ_ONLY);
        assertTask(registered, "assert-product", TaskEffect.READ_ONLY, TaskCompensationMode.READ_ONLY);
        assertTask(registered, "assert-channel-stock-path", TaskEffect.READ_ONLY, TaskCompensationMode.READ_ONLY);
        assertTask(registered, "write-publication", TaskEffect.MUTATING, TaskCompensationMode.COMPENSATED);
    }

    @Test
    void generatedMermaidDiagramMatchesSpecSnapshot() throws IOException {
        Path specPath = resolveSpecPath();
        String markdown = Files.readString(specPath);
        int startIndex = markdown.indexOf(DIAGRAM_START);
        int endIndex = markdown.indexOf(DIAGRAM_END);
        assertThat(startIndex).isGreaterThanOrEqualTo(0);
        assertThat(endIndex).isGreaterThan(startIndex);
        String documentedDiagram = markdown.substring(startIndex + DIAGRAM_START.length(), endIndex);
        String generatedDiagram = WorkflowDiagram.mermaid(provider.definition());
        assertThat(documentedDiagram).isEqualTo(generatedDiagram);
    }

    @Test
    void roundTripsInputWithScalarIdEncodingAndNullableOptionalLists() {
        CreateSellableProductInput omittedInput = minimalInput(null, null, null);
        String omittedJson = codec.writeTyped(omittedInput);
        assertThat(omittedJson).contains("\"" + omittedInput.merchantId().getValue() + "\"");

        CreateSellableProductInput restoredOmitted = codec.readTyped(omittedJson, CreateSellableProductInput.class);
        assertThat(restoredOmitted).isEqualTo(omittedInput);
        assertThat(restoredOmitted.medias()).isNull();
        assertThat(restoredOmitted.descriptions()).isNull();

        CreateSellableProductInput clearInput = minimalInput(List.of(), List.of(), "DRAFT");
        String clearJson = codec.writeTyped(clearInput);
        CreateSellableProductInput restoredClear = codec.readTyped(clearJson, CreateSellableProductInput.class);
        assertThat(restoredClear.medias()).isNotNull().isEmpty();
        assertThat(restoredClear.descriptions()).isNotNull().isEmpty();
    }

    @Test
    void startPolicyEnforcesScopePricingInventoryAndBatchBounds() {
        CreateSellableProductInput valid = fullInput();
        provider.validateStart(valid.merchantId().getValue(), valid);

        assertThatThrownBy(() -> provider.validateStart("other-merchant", valid))
                .isInstanceOf(SecurityException.class);

        CreateSellableProductInput missingPricing = new CreateSellableProductInput(
                valid.merchantId(),
                valid.actorId(),
                valid.product(),
                valid.variantTypes(),
                valid.medias(),
                valid.descriptions(),
                List.of(),
                valid.inventoryLines(),
                valid.publicationLines()
        );
        assertThatThrownBy(() -> provider.validateStart(valid.merchantId().getValue(), missingPricing))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("pricing line");

        CreateSellableProductInput missingInventory = new CreateSellableProductInput(
                valid.merchantId(),
                valid.actorId(),
                valid.product(),
                valid.variantTypes(),
                valid.medias(),
                valid.descriptions(),
                valid.pricingLines(),
                List.of(),
                valid.publicationLines()
        );
        assertThatThrownBy(() -> provider.validateStart(valid.merchantId().getValue(), missingInventory))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Inventory lines are required");

        CreateSellableProductInput unmanagedBase = minimalInput(null, null, null);
        CreateSellableProductInput unexpectedInventory = new CreateSellableProductInput(
                unmanagedBase.merchantId(),
                unmanagedBase.actorId(),
                unmanagedBase.product(),
                unmanagedBase.variantTypes(),
                null,
                null,
                unmanagedBase.pricingLines(),
                List.of(new CreateSellableProductInput.InventoryLine("SKU-1", newId(), 5, null, null, null, null)),
                List.of()
        );
        assertThatThrownBy(() -> provider.validateStart(unmanagedBase.merchantId().getValue(), unexpectedInventory))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must be absent");

        CreateSellableProductInput unknownPublicationSku = new CreateSellableProductInput(
                unmanagedBase.merchantId(),
                unmanagedBase.actorId(),
                unmanagedBase.product(),
                unmanagedBase.variantTypes(),
                null,
                null,
                unmanagedBase.pricingLines(),
                List.of(),
                List.of(new CreateSellableProductInput.PublicationLine("SKU-UNKNOWN", newId()))
        );
        assertThatThrownBy(() -> provider.validateStart(unmanagedBase.merchantId().getValue(), unknownPublicationSku))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("unknown SKU");

        List<CatalogWorkflowPayloads.Media> oversizedMedias = new ArrayList<>();
        for (int index = 0; index < CreateSellableProductWorkflowNames.MAX_BATCH_SIZE + 1; index++) {
            oversizedMedias.add(new CatalogWorkflowPayloads.Media(null, "media/" + index + ".png", "image/png", index));
        }
        CreateSellableProductInput oversizedInput = minimalInput(oversizedMedias, null, null);
        assertThatThrownBy(() -> provider.validateStart(oversizedInput.merchantId().getValue(), oversizedInput))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("maximum batch size");
    }

    @Test
    void executesFullPathInSixSemanticLockWavesAndProjectsResultLocally() {
        WorkflowTransitionEngine engine = new WorkflowTransitionEngine(fingerprint);
        WorkflowDefinition<CreateSellableProductInput, CreateSellableProductResult> definition = provider.definition();
        CreateSellableProductInput input = fullInput();
        Id productId = newId();
        Id variantId = newId();
        Id priceSetId = newId();
        Id inventoryItemId = newId();
        Id salesChannelId = input.publicationLines().getFirst().salesChannelId();

        WorkflowTransition wave1 = engine.start(
                definition,
                "exec-full",
                input.merchantId().getValue(),
                CreateSellableProductWorkflowNames.PAYLOAD_VERSION,
                input,
                FIXED_TIME
        );
        WorkflowDispatch createDispatch = singleDispatch(wave1);
        assertThat(createDispatch.nodeId()).isEqualTo("create-product");
        assertThat(createDispatch.operation()).isEqualTo(CatalogSteps.OP_CREATE_PRODUCT_SET);
        CatalogWorkflowPayloads.ProductCreated productCreated = new CatalogWorkflowPayloads.ProductCreated(
                productId,
                List.of(new CatalogWorkflowPayloads.Variant(variantId, "SKU-1", null, true, List.of()))
        );

        WorkflowTransition wave2 = acceptSuccess(engine, definition, wave1.state(), createDispatch, productCreated, "m1");
        assertThat(wave2.dispatches()).hasSize(2);
        assertThat(wave2.dispatches().stream().map(WorkflowDispatch::operation).toList())
                .containsExactly(CatalogSteps.OP_REPLACE_MEDIA, CatalogSteps.OP_REPLACE_DESCRIPTIONS);
        WorkflowTransition afterMedia = acceptSuccess(
                engine, definition, wave2.state(), wave2.dispatches().get(0), WorkflowUnit.INSTANCE, "m2");
        assertThat(afterMedia.dispatches()).isEmpty();

        WorkflowTransition wave3 = acceptSuccess(
                engine, definition, afterMedia.state(), wave2.dispatches().get(1), WorkflowUnit.INSTANCE, "m3");
        assertThat(wave3.dispatches()).hasSize(2);
        WorkflowDispatch priceDispatch = wave3.dispatches().get(0);
        WorkflowDispatch inventoryDispatch = wave3.dispatches().get(1);
        assertThat(priceDispatch.operation()).isEqualTo(PricingSteps.OP_CREATE_VARIANT_PRICE_SETS);
        assertThat(inventoryDispatch.operation()).isEqualTo(InventorySteps.OP_CREATE_ITEMS);

        WorkflowTransition afterPrices = acceptSuccess(
                engine, definition, wave3.state(), priceDispatch,
                new PricingWorkflowPayloads.PricesWritten(List.of(priceSetId)), "m4");
        assertThat(afterPrices.dispatches()).isEmpty();

        WorkflowTransition wave4 = acceptSuccess(
                engine, definition, afterPrices.state(), inventoryDispatch,
                new InventoryWorkflowPayloads.InventoryWritten(List.of(inventoryItemId)), "m5");
        WorkflowDispatch statusDispatch = singleDispatch(wave4);
        assertThat(statusDispatch.operation()).isEqualTo(CatalogSteps.OP_APPLY_STATUS);
        CatalogWorkflowPayloads.StatusChange statusChange = (CatalogWorkflowPayloads.StatusChange) statusDispatch.input();
        assertThat(statusChange.status()).isEqualTo("ACTIVE");

        WorkflowTransition wave5 = acceptSuccess(
                engine, definition, wave4.state(), statusDispatch, WorkflowUnit.INSTANCE, "m6");
        assertThat(wave5.dispatches()).hasSize(3);
        assertThat(wave5.dispatches().stream().map(WorkflowDispatch::operation).toList())
                .containsExactly(
                        SalesChannelSteps.OP_ASSERT_PUBLICATION_TARGETS,
                        CatalogSteps.OP_ASSERT_PRODUCT_ELIGIBILITY,
                        InventorySteps.OP_ASSERT_STOCK_PATHS
                );

        WorkflowTransition afterAssert1 = acceptSuccess(
                engine, definition, wave5.state(), wave5.dispatches().get(0), WorkflowUnit.INSTANCE, "m7");
        WorkflowTransition afterAssert2 = acceptSuccess(
                engine, definition, afterAssert1.state(), wave5.dispatches().get(1), WorkflowUnit.INSTANCE, "m8");
        WorkflowTransition wave6 = acceptSuccess(
                engine, definition, afterAssert2.state(), wave5.dispatches().get(2), WorkflowUnit.INSTANCE, "m9");

        WorkflowDispatch publishDispatch = singleDispatch(wave6);
        assertThat(publishDispatch.operation()).isEqualTo(CatalogSteps.OP_PUBLISH_TARGETS);
        CatalogWorkflowPayloads.PublicationChanges changes = new CatalogWorkflowPayloads.PublicationChanges(
                List.of(new CatalogWorkflowPayloads.Publication(salesChannelId, variantId, "SKU-1"))
        );
        WorkflowTransition completed = acceptSuccess(
                engine, definition, wave6.state(), publishDispatch, changes, "m10");

        assertThat(completed.dispatches()).isEmpty();
        assertThat(completed.state().status()).isEqualTo(ExecutionStatus.COMPLETED);

        CreateSellableProductResult result = (CreateSellableProductResult) completed.state().result();
        assertThat(result.productId()).isEqualTo(productId);
        assertThat(result.variants()).containsExactly(new CreateSellableProductResult.VariantRef(variantId, "SKU-1"));
        assertThat(result.priceSetIds()).containsExactly(priceSetId);
        assertThat(result.inventoryItemIds()).containsExactly(inventoryItemId);
        assertThat(result.publishedTargets()).containsExactly(
                new CreateSellableProductResult.PublishedTarget(salesChannelId, variantId, "SKU-1")
        );
    }

    @Test
    void skipsOptionalStepsWhenOmittedAndCompletesLocally() {
        WorkflowTransitionEngine engine = new WorkflowTransitionEngine(fingerprint);
        WorkflowDefinition<CreateSellableProductInput, CreateSellableProductResult> definition = provider.definition();
        CreateSellableProductInput input = minimalInput(null, null, null);
        Id productId = newId();
        Id variantId = newId();
        Id priceSetId = newId();

        WorkflowTransition start = engine.start(
                definition,
                "exec-minimal",
                input.merchantId().getValue(),
                CreateSellableProductWorkflowNames.PAYLOAD_VERSION,
                input,
                FIXED_TIME
        );
        WorkflowDispatch createDispatch = singleDispatch(start);
        CatalogWorkflowPayloads.ProductCreated productCreated = new CatalogWorkflowPayloads.ProductCreated(
                productId,
                List.of(new CatalogWorkflowPayloads.Variant(variantId, "SKU-1", null, false, List.of()))
        );
        WorkflowTransition afterCreate = acceptSuccess(engine, definition, start.state(), createDispatch, productCreated, "m1");

        WorkflowDispatch priceDispatch = singleDispatch(afterCreate);
        assertThat(priceDispatch.operation()).isEqualTo(PricingSteps.OP_CREATE_VARIANT_PRICE_SETS);
        WorkflowTransition completed = acceptSuccess(
                engine,
                definition,
                afterCreate.state(),
                priceDispatch,
                new PricingWorkflowPayloads.PricesWritten(List.of(priceSetId)),
                "m2"
        );

        assertThat(completed.state().status()).isEqualTo(ExecutionStatus.COMPLETED);
        assertThat(completed.state().node("replace-medias").status()).isEqualTo(NodeExecutionStatus.SKIPPED);
        assertThat(completed.state().node("replace-descriptions").status()).isEqualTo(NodeExecutionStatus.SKIPPED);
        assertThat(completed.state().node("apply-status").status()).isEqualTo(NodeExecutionStatus.SKIPPED);
        assertThat(completed.state().node("create-inventory-items").status()).isEqualTo(NodeExecutionStatus.SKIPPED);
        assertThat(completed.state().node("publish-product").status()).isEqualTo(NodeExecutionStatus.SKIPPED);

        CreateSellableProductResult result = (CreateSellableProductResult) completed.state().result();
        assertThat(result.productId()).isEqualTo(productId);
        assertThat(result.priceSetIds()).containsExactly(priceSetId);
        assertThat(result.inventoryItemIds()).isEmpty();
        assertThat(result.publishedTargets()).isEmpty();
    }

    @Test
    void runsEmptyMediaAndDescriptionClearAndSkipsPublicationWhenDraft() {
        WorkflowTransitionEngine engine = new WorkflowTransitionEngine(fingerprint);
        WorkflowDefinition<CreateSellableProductInput, CreateSellableProductResult> definition = provider.definition();
        CreateSellableProductInput base = minimalInput(List.of(), List.of(), "DRAFT");
        CreateSellableProductInput input = new CreateSellableProductInput(
                base.merchantId(),
                base.actorId(),
                base.product(),
                base.variantTypes(),
                List.of(),
                List.of(),
                base.pricingLines(),
                List.of(),
                List.of(new CreateSellableProductInput.PublicationLine("SKU-1", newId()))
        );
        Id productId = newId();
        Id variantId = newId();
        Id priceSetId = newId();

        WorkflowTransition start = engine.start(
                definition,
                "exec-draft",
                input.merchantId().getValue(),
                CreateSellableProductWorkflowNames.PAYLOAD_VERSION,
                input,
                FIXED_TIME
        );
        WorkflowTransition wave2 = acceptSuccess(
                engine, definition, start.state(), singleDispatch(start),
                new CatalogWorkflowPayloads.ProductCreated(
                        productId,
                        List.of(new CatalogWorkflowPayloads.Variant(variantId, "SKU-1", null, false, List.of()))
                ), "d1");

        assertThat(wave2.dispatches()).hasSize(2);
        WorkflowTransition afterMedia = acceptSuccess(
                engine, definition, wave2.state(), wave2.dispatches().get(0), WorkflowUnit.INSTANCE, "d2");
        WorkflowTransition wave3 = acceptSuccess(
                engine, definition, afterMedia.state(), wave2.dispatches().get(1), WorkflowUnit.INSTANCE, "d3");
        WorkflowTransition wave4 = acceptSuccess(
                engine, definition, wave3.state(), singleDispatch(wave3),
                new PricingWorkflowPayloads.PricesWritten(List.of(priceSetId)), "d4");
        WorkflowTransition completed = acceptSuccess(
                engine, definition, wave4.state(), singleDispatch(wave4), WorkflowUnit.INSTANCE, "d5");

        assertThat(completed.state().status()).isEqualTo(ExecutionStatus.COMPLETED);
        assertThat(completed.state().choices()).containsEntry("publish-product", "skip");
    }

    @Test
    void compensatesWithCompactUndoPayloadsInReverseLifoWavesWhenPublishFails() {
        WorkflowTransitionEngine engine = new WorkflowTransitionEngine(fingerprint);
        WorkflowDefinition<CreateSellableProductInput, CreateSellableProductResult> definition = provider.definition();
        CreateSellableProductInput input = fullInput();
        Id productId = newId();
        Id variantId = newId();
        Id priceSetId = newId();
        Id inventoryItemId = newId();

        WorkflowTransition wave1 = engine.start(
                definition,
                "exec-rollback",
                input.merchantId().getValue(),
                CreateSellableProductWorkflowNames.PAYLOAD_VERSION,
                input,
                FIXED_TIME
        );
        WorkflowTransition wave2 = acceptSuccess(
                engine, definition, wave1.state(), singleDispatch(wave1),
                new CatalogWorkflowPayloads.ProductCreated(
                        productId,
                        List.of(new CatalogWorkflowPayloads.Variant(variantId, "SKU-1", null, true, List.of()))
                ), "r1");
        WorkflowTransition afterMedia = acceptSuccess(
                engine, definition, wave2.state(), wave2.dispatches().get(0), WorkflowUnit.INSTANCE, "r2");
        WorkflowTransition wave3 = acceptSuccess(
                engine, definition, afterMedia.state(), wave2.dispatches().get(1), WorkflowUnit.INSTANCE, "r3");
        WorkflowTransition afterPrices = acceptSuccess(
                engine, definition, wave3.state(), wave3.dispatches().get(0),
                new PricingWorkflowPayloads.PricesWritten(List.of(priceSetId)), "r4");
        WorkflowTransition wave4 = acceptSuccess(
                engine, definition, afterPrices.state(), wave3.dispatches().get(1),
                new InventoryWorkflowPayloads.InventoryWritten(List.of(inventoryItemId)), "r5");
        WorkflowTransition wave5 = acceptSuccess(
                engine, definition, wave4.state(), singleDispatch(wave4), WorkflowUnit.INSTANCE, "r6");
        WorkflowTransition afterA1 = acceptSuccess(
                engine, definition, wave5.state(), wave5.dispatches().get(0), WorkflowUnit.INSTANCE, "r7");
        WorkflowTransition afterA2 = acceptSuccess(
                engine, definition, afterA1.state(), wave5.dispatches().get(1), WorkflowUnit.INSTANCE, "r8");
        WorkflowTransition wave6 = acceptSuccess(
                engine, definition, afterA2.state(), wave5.dispatches().get(2), WorkflowUnit.INSTANCE, "r9");

        WorkflowDispatch publishDispatch = singleDispatch(wave6);
        WorkflowSignal publishFailure = new WorkflowSignal(
                "r10",
                wave6.state().executionId(),
                publishDispatch.nodeId(),
                publishDispatch.logicalOperationId(),
                publishDispatch.attemptId(),
                publishDispatch.attempt(),
                WorkflowPhase.FORWARD,
                WorkflowSignalOutcome.FAILED,
                null,
                WorkflowFailureClassification.NON_RETRYABLE,
                "catalog.publish.failed",
                "Channel unavailable",
                CreateSellableProductWorkflowNames.PAYLOAD_VERSION,
                FIXED_TIME.plusSeconds(2)
        );
        WorkflowTransition compWave1 = engine.accept(definition, wave6.state(), publishFailure, FIXED_TIME.plusSeconds(2));

        assertThat(compWave1.state().status()).isEqualTo(ExecutionStatus.COMPENSATING);
        assertThat(compWave1.dispatches()).hasSize(2);
        assertThat(compWave1.dispatches().stream().map(WorkflowDispatch::operation).toList())
                .containsExactly(PricingSteps.OP_DELETE_PRICE_SETS, InventorySteps.OP_DISCONTINUE_ITEMS);
        assertThat(compWave1.dispatches().get(0).input())
                .isEqualTo(new PricingWorkflowPayloads.DeletePriceSetsUndo(input.merchantId(), List.of(priceSetId)));
        assertThat(compWave1.dispatches().get(1).input())
                .isEqualTo(new InventoryWorkflowPayloads.DiscontinueItemsUndo(
                        input.merchantId(), input.actorId(), List.of(inventoryItemId)
                ));

        WorkflowTransition afterPriceComp = acceptCompensationSuccess(
                engine, definition, compWave1.state(), compWave1.dispatches().get(0), "c1");
        assertThat(afterPriceComp.dispatches()).isEmpty();

        WorkflowTransition compWave2 = acceptCompensationSuccess(
                engine, definition, afterPriceComp.state(), compWave1.dispatches().get(1), "c2");
        WorkflowDispatch deleteProductDispatch = singleDispatch(compWave2);
        assertThat(deleteProductDispatch.operation()).isEqualTo(CatalogSteps.OP_DELETE_PRODUCT);
        assertThat(deleteProductDispatch.input())
                .isEqualTo(new CatalogWorkflowPayloads.DeleteProductUndo(input.merchantId(), productId));

        WorkflowTransition compensated = acceptCompensationSuccess(
                engine, definition, compWave2.state(), deleteProductDispatch, "c3");
        assertThat(compensated.state().status()).isEqualTo(ExecutionStatus.COMPENSATED);
        assertThat(compensated.dispatches()).isEmpty();
    }

    private static Path resolveSpecPath() {
        Path direct = Path.of("docs/spec/workflows/create-sellable-product-workflow.md");
        if (Files.exists(direct)) {
            return direct;
        }
        return Path.of("../../../docs/spec/workflows/create-sellable-product-workflow.md").normalize();
    }

    private static WorkflowDispatch singleDispatch(WorkflowTransition transition) {
        assertThat(transition.dispatches()).hasSize(1);
        return transition.dispatches().getFirst();
    }

    private static WorkflowTransition acceptSuccess(
            WorkflowTransitionEngine engine,
            WorkflowDefinition<?, ?> definition,
            WorkflowExecutionState state,
            WorkflowDispatch dispatch,
            Object payload,
            String messageId
    ) {
        WorkflowSignal signal = new WorkflowSignal(
                messageId,
                state.executionId(),
                dispatch.nodeId(),
                dispatch.logicalOperationId(),
                dispatch.attemptId(),
                dispatch.attempt(),
                WorkflowPhase.FORWARD,
                WorkflowSignalOutcome.SUCCEEDED,
                payload,
                WorkflowFailureClassification.UNCLASSIFIED,
                null,
                null,
                CreateSellableProductWorkflowNames.PAYLOAD_VERSION,
                FIXED_TIME.plusSeconds(1)
        );
        return engine.accept(definition, state, signal, FIXED_TIME.plusSeconds(1));
    }

    private static WorkflowTransition acceptCompensationSuccess(
            WorkflowTransitionEngine engine,
            WorkflowDefinition<?, ?> definition,
            WorkflowExecutionState state,
            WorkflowDispatch dispatch,
            String messageId
    ) {
        WorkflowSignal signal = new WorkflowSignal(
                messageId,
                state.executionId(),
                dispatch.nodeId(),
                dispatch.logicalOperationId(),
                dispatch.attemptId(),
                dispatch.attempt(),
                WorkflowPhase.COMPENSATION,
                WorkflowSignalOutcome.SUCCEEDED,
                WorkflowUnit.INSTANCE,
                WorkflowFailureClassification.UNCLASSIFIED,
                null,
                null,
                CreateSellableProductWorkflowNames.PAYLOAD_VERSION,
                FIXED_TIME.plusSeconds(3)
        );
        return engine.accept(definition, state, signal, FIXED_TIME.plusSeconds(3));
    }

    private static void assertTask(
            WorkflowDefinition<?, ?> definition,
            String nodeId,
            TaskEffect expectedEffect,
            TaskCompensationMode expectedMode
    ) {
        WorkflowNode node = definition.nodes().get(nodeId);
        assertThat(node).isInstanceOf(TaskNode.class);
        TaskNode<?, ?, ?, ?> taskNode = (TaskNode<?, ?, ?, ?>) node;
        assertThat(taskNode.effect()).isEqualTo(expectedEffect);
        assertThat(taskNode.compensationMode()).isEqualTo(expectedMode);
    }

    private static CreateSellableProductInput fullInput() {
        Id merchantId = newId();
        Id actorId = newId();
        Id categoryId = newId();
        Id typeId = newId();
        Id optionId = newId();
        Id locationId = newId();
        Id salesChannelId = newId();

        CreateSellableProductInput.Variant variant = new CreateSellableProductInput.Variant(
                "SKU-1",
                "color:red",
                true,
                List.of(new CatalogWorkflowPayloads.Variation(typeId, optionId))
        );
        CreateSellableProductInput.Product product = new CreateSellableProductInput.Product(
                "Running Shoe",
                categoryId,
                "NEW",
                "running-shoe",
                "ACTIVE",
                List.of(variant)
        );
        return new CreateSellableProductInput(
                merchantId,
                actorId,
                product,
                List.of(new CatalogWorkflowPayloads.VariantType(
                        typeId,
                        List.of(new CatalogWorkflowPayloads.VariantOption(optionId, "Red"))
                )),
                List.of(new CatalogWorkflowPayloads.Media(null, "products/shoe.png", "image/png", 0)),
                List.of(new CatalogWorkflowPayloads.Description(null, "main", "Overview", "Lightweight shoe")),
                List.of(new CreateSellableProductInput.PricingLine(
                        "SKU-1",
                        "Base price",
                        "USD",
                        new BigDecimal("99.50"),
                        1,
                        null,
                        List.of(new PricingWorkflowPayloads.Rule("region", "us", "EQ", 1))
                )),
                List.of(new CreateSellableProductInput.InventoryLine("SKU-1", locationId, 20, 5, 10, 25, 100)),
                List.of(new CreateSellableProductInput.PublicationLine("SKU-1", salesChannelId))
        );
    }

    private static CreateSellableProductInput minimalInput(
            List<CatalogWorkflowPayloads.Media> medias,
            List<CatalogWorkflowPayloads.Description> descriptions,
            String status
    ) {
        Id merchantId = newId();
        Id actorId = newId();
        Id categoryId = newId();
        CreateSellableProductInput.Variant variant = new CreateSellableProductInput.Variant(
                "SKU-1",
                null,
                false,
                List.of()
        );
        CreateSellableProductInput.Product product = new CreateSellableProductInput.Product(
                "Simple Item",
                categoryId,
                "NEW",
                "simple-item",
                status,
                List.of(variant)
        );
        return new CreateSellableProductInput(
                merchantId,
                actorId,
                product,
                List.of(),
                medias,
                descriptions,
                List.of(new CreateSellableProductInput.PricingLine(
                        "SKU-1",
                        "Default",
                        "USD",
                        new BigDecimal("19.99"),
                        1,
                        null,
                        List.of()
                )),
                List.of(),
                List.of()
        );
    }

    private static Id newId() {
        return new CommonId(UUID.randomUUID().toString());
    }

    private static ObjectProvider<WorkflowDefinitionProvider<?, ?>> providerOf(
            WorkflowDefinitionProvider<?, ?> provider
    ) {
        return new ObjectProvider<>() {
            @Override
            public WorkflowDefinitionProvider<?, ?> getObject(Object... args) {
                return provider;
            }

            @Override
            public WorkflowDefinitionProvider<?, ?> getIfAvailable() {
                return provider;
            }

            @Override
            public WorkflowDefinitionProvider<?, ?> getIfUnique() {
                return provider;
            }

            @Override
            public WorkflowDefinitionProvider<?, ?> getObject() {
                return provider;
            }

            @Override
            public Stream<WorkflowDefinitionProvider<?, ?>> orderedStream() {
                return Stream.of(provider);
            }
        };
    }
}
