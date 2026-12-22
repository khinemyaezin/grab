package com.grab.service.merchandising.internal.workflow;

import com.catalog.application.model.read.AssertProductPublishableQuery;
import com.catalog.application.model.read.AssertProductUpdatableQuery;
import com.catalog.application.model.read.AssertProductUpdatableResult;
import com.catalog.application.model.read.AssertVariantUpdatableQuery;
import com.catalog.application.model.read.AssertVariantUpdatableResult;
import com.catalog.application.model.write.ApplyProductStatusCommand;
import com.catalog.application.model.write.CreateProductSetCommand;
import com.catalog.application.model.write.CreateProductSetResult;
import com.catalog.application.model.write.DeleteProductCommand;
import com.catalog.application.model.write.FinalizeRemovedVariantsCommand;
import com.catalog.application.model.write.ProductBeforeSnapshot;
import com.catalog.application.model.write.PublishProductTargetsCommand;
import com.catalog.application.model.write.PublishProductTargetsCommand;
import com.catalog.application.model.write.PublishProductTargetsResult;
import com.catalog.application.model.write.ReplaceProductDescriptionsCommand;
import com.catalog.application.model.write.ReplaceProductMediaCommand;
import com.catalog.application.model.write.RestoreProductSnapshotCommand;
import com.catalog.application.model.write.RestoreVariantCommand;
import com.catalog.application.model.write.UnpublishProductTargetsCommand;
import com.catalog.application.model.write.UnpublishProductTargetsResult;
import com.catalog.application.model.write.UpdateProductCommand;
import com.catalog.application.model.write.UpdateProductResult;
import com.catalog.application.model.write.UpdateVariantCommand;
import com.catalog.application.model.write.UpdateVariantResult;
import com.grab.framework.cqrs.command.Command;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.Query;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.id.impl.UuidGenerator;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.event.workflow.sellableproduct.create.ApplyStatusStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateInventoryItemsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateInventoryItemsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateProductSetStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateProductSetStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateSellableProductInput;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateVariantPriceSetsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateVariantPriceSetsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.create.DeletePriceSetsUndo;
import com.grab.service.contract.event.workflow.sellableproduct.create.DeleteProductUndo;
import com.grab.service.contract.event.workflow.sellableproduct.create.DiscontinueInventoryUndo;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AdjustInventoryItemsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AdjustInventoryItemsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AssertProductPublishableStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.AssertStockPathsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.DescriptionInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.MediaInput;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PricePair;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PublishTargetsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PublishTargetsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.shared.PublishedTarget;
import com.grab.service.contract.event.workflow.sellableproduct.shared.ReplaceDescriptionsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.ReplaceMediaStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.RepublishTargetsUndo;
import com.grab.service.contract.event.workflow.sellableproduct.shared.ResolvedVariant;
import com.grab.service.contract.event.workflow.sellableproduct.shared.RevertVariantPricesUndo;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UnpublishTargetsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UnpublishTargetsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UnpublishTargetsUndo;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UpsertVariantPricesStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UpsertVariantPricesStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.update.AssertProductUpdatableStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.update.AssertProductUpdatableStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.update.FinalizeRemovedVariantsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.update.RestoreProductSnapshotUndo;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateProductStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateProductStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateSellableProductInput;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.AssertVariantUpdatableStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.AssertVariantUpdatableStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.RestoreVariantUndo;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateVariantStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateVariantStepResult;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.ApplyProductStatusStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.AssertProductPublishableStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.AssertProductUpdatableStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.AssertVariantUpdatableStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.CreateProductSetStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.FinalizeRemovedVariantsStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.PublishTargetsStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.ReplaceProductDescriptionsStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.ReplaceProductMediaStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.UnpublishTargetsForwardStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.UpdateProductStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.UpdateVariantStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.ApplyProductStatusWorkflowMapperImpl;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.AssertProductPublishableWorkflowMapperImpl;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.AssertProductUpdatableWorkflowMapperImpl;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.AssertVariantUpdatableWorkflowMapperImpl;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.CreateProductSetWorkflowMapperImpl;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.DeleteProductWorkflowMapperImpl;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.FinalizeRemovedVariantsWorkflowMapperImpl;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.PublishTargetsWorkflowMapperImpl;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.ReplaceProductDescriptionsWorkflowMapperImpl;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.ReplaceProductMediaWorkflowMapperImpl;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.RepublishTargetsWorkflowMapperImpl;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.RestoreProductSnapshotWorkflowMapperImpl;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.RestoreVariantWorkflowMapperImpl;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.UnpublishTargetsForwardWorkflowMapperImpl;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.UnpublishTargetsWorkflowMapperImpl;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.UpdateProductWorkflowMapperImpl;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.UpdateVariantWorkflowMapperImpl;
import com.grab.service.merchandising.internal.error.MerchandisingWorkflowException;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.AdjustInventoryItemsStepHandler;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.AssertStockPathsStepHandler;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.CreateInventoryItemsStepHandler;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.mapper.AdjustInventoryItemsWorkflowMapperImpl;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.mapper.AssertStockPathsWorkflowMapperImpl;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.mapper.CreateInventoryItemsWorkflowMapperImpl;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.mapper.DiscontinueInventoryItemsWorkflowMapperImpl;
import com.grab.service.merchandising.pricing.internal.adapter.inbound.workflow.CreateVariantPriceSetsStepHandler;
import com.grab.service.merchandising.pricing.internal.adapter.inbound.workflow.UpsertVariantPricesStepHandler;
import com.grab.service.merchandising.pricing.internal.adapter.inbound.workflow.mapper.CreateVariantPriceSetsWorkflowMapperImpl;
import com.grab.service.merchandising.pricing.internal.adapter.inbound.workflow.mapper.DeletePriceSetsWorkflowMapperImpl;
import com.grab.service.merchandising.pricing.internal.adapter.inbound.workflow.mapper.RevertVariantPricesWorkflowMapperImpl;
import com.grab.service.merchandising.pricing.internal.adapter.inbound.workflow.mapper.UpsertVariantPricesWorkflowMapperImpl;
import com.inventory.application.model.read.AssertChannelStockPathsQuery;
import com.inventory.application.model.write.AdjustInventoryItemsBatchCommand;
import com.inventory.application.model.write.AdjustInventoryItemsBatchResult;
import com.inventory.application.model.write.CreateInventoryItemsBatchCommand;
import com.inventory.application.model.write.CreateInventoryItemsBatchResult;
import com.inventory.application.model.write.DiscontinueInventoryItemsBatchCommand;
import com.inventory.domain.enums.AdjustmentReason;
import com.pricing.application.model.write.CreateVariantPriceSetsBatchCommand;
import com.pricing.application.model.write.CreateVariantPriceSetsBatchResult;
import com.pricing.application.model.write.DeletePriceSetsBatchCommand;
import com.pricing.application.model.write.RevertVariantPricesBatchCommand;
import com.pricing.application.model.write.UpsertVariantPricesBatchCommand;
import com.pricing.application.model.write.UpsertVariantPricesBatchResult;
import io.workflow.domain.core.identity.WorkflowUnit;
import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.participant.handler.StepCall;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MerchandisingSellableProductStepHandlersTest {

    private static final String MERCHANT_ID = "merchant-1";
    private static final String ACTOR_ID = "actor-1";

    @Test
    void invokeAndCompensate_validWorkflowSteps_dispatchesSingleCommandPerStep() {
        List<Command<?>> dispatched = new ArrayList<>();
        CommandBus commandBus = new CommandBus() {
            @Override
            @SuppressWarnings("unchecked")
            public <R> R dispatch(Command<R> command) {
                dispatched.add(command);
                if (command instanceof CreateProductSetCommand) {
                    return (R) new CreateProductSetResult(
                            "prod-1",
                            List.of(new CreateProductSetResult.VariantRef("var-1", "SKU-1")),
                            "DRAFT"
                    );
                }
                if (command instanceof CreateVariantPriceSetsBatchCommand) {
                    return (R) new CreateVariantPriceSetsBatchResult(
                            List.of(new CreateVariantPriceSetsBatchResult.AssignedPair("var-1", "SKU-1", "ps-1"))
                    );
                }
                if (command instanceof CreateInventoryItemsBatchCommand) {
                    return (R) new CreateInventoryItemsBatchResult(List.of("inv-1"));
                }
                if (command instanceof PublishProductTargetsCommand) {
                    return (R) new PublishProductTargetsResult(
                            List.of(new PublishProductTargetsResult.PublishedTarget("var-1", "ch-1"))
                    );
                }
                return null;
            }
        };

        StepCall forwardCall = stepCall(MERCHANT_ID, WorkflowPhase.FORWARD);
        StepCall compCall = stepCall(MERCHANT_ID, WorkflowPhase.COMPENSATION);

        CreateProductSetStepHandler createProductHandler = new CreateProductSetStepHandler(
                commandBus,
                injectIdMapper(new CreateProductSetWorkflowMapperImpl()),
                injectIdMapper(new DeleteProductWorkflowMapperImpl())
        );
        CreateProductSetStepRequest createReq = new CreateProductSetStepRequest(
                MERCHANT_ID,
                new CreateSellableProductInput.ProductInput(
                        "Shirt", "cat-1", "NEW", null, "shirt", "DRAFT",
                        List.of(new CreateSellableProductInput.VariantInput("SKU-1", null, List.of(), true))
                ),
                List.of()
        );
        CreateProductSetStepResult created = createProductHandler.invoke(createReq, forwardCall);
        assertThat(created.productId()).isEqualTo("prod-1");
        assertThat(created.variants()).containsExactly(
                new ResolvedVariant("var-1", "SKU-1")
        );

        ReplaceProductMediaStepHandler mediaHandler = new ReplaceProductMediaStepHandler(
                commandBus,
                injectIdMapper(new ReplaceProductMediaWorkflowMapperImpl())
        );
        WorkflowUnit mediaAck = mediaHandler.invoke(
                new ReplaceMediaStepRequest(MERCHANT_ID, "prod-1",
                        List.of(new MediaInput(null, "k1", "image/png", 0))),
                forwardCall
        );
        assertThat(mediaAck).isEqualTo(WorkflowUnit.INSTANCE);

        ReplaceProductDescriptionsStepHandler descHandler = new ReplaceProductDescriptionsStepHandler(
                commandBus,
                injectIdMapper(new ReplaceProductDescriptionsWorkflowMapperImpl())
        );
        descHandler.invoke(
                new ReplaceDescriptionsStepRequest(MERCHANT_ID, "prod-1",
                        List.of(new DescriptionInput(null, "main", "Main", "Body"))),
                forwardCall
        );

        ApplyProductStatusStepHandler statusHandler = new ApplyProductStatusStepHandler(
                commandBus,
                injectIdMapper(new ApplyProductStatusWorkflowMapperImpl())
        );
        statusHandler.invoke(new ApplyStatusStepRequest(MERCHANT_ID, "prod-1", "ACTIVE"), forwardCall);

        CreateVariantPriceSetsStepHandler pricingHandler = new CreateVariantPriceSetsStepHandler(
                commandBus,
                injectIdMapper(new CreateVariantPriceSetsWorkflowMapperImpl()),
                injectIdMapper(new DeletePriceSetsWorkflowMapperImpl())
        );
        CreateVariantPriceSetsStepResult priceResult = pricingHandler.invoke(
                new CreateVariantPriceSetsStepRequest(
                        MERCHANT_ID, "prod-1",
                        List.of(new CreateVariantPriceSetsStepRequest.PricingAssignmentLine(
                                "var-1", "SKU-1", "Default", "USD", BigDecimal.TEN, 1, 5, List.of()
                        ))
                ),
                forwardCall
        );
        assertThat(priceResult.pricePairs()).containsExactly(
                new PricePair("var-1", "SKU-1", "ps-1")
        );

        CreateInventoryItemsStepHandler inventoryHandler = new CreateInventoryItemsStepHandler(
                commandBus,
                injectIdMapper(new CreateInventoryItemsWorkflowMapperImpl()),
                injectIdMapper(new DiscontinueInventoryItemsWorkflowMapperImpl())
        );
        CreateInventoryItemsStepResult invResult = inventoryHandler.invoke(
                new CreateInventoryItemsStepRequest(
                        MERCHANT_ID, ACTOR_ID,
                        List.of(new CreateInventoryItemsStepRequest.InventoryItemLine(
                                "var-1", "SKU-1", "loc-1", 10, 2, 5, 10, 100
                        ))
                ),
                forwardCall
        );
        assertThat(invResult.inventoryItemIds()).containsExactly("inv-1");

        PublishTargetsStepHandler publishHandler = new PublishTargetsStepHandler(
                commandBus,
                injectIdMapper(new PublishTargetsWorkflowMapperImpl()),
                injectIdMapper(new UnpublishTargetsWorkflowMapperImpl())
        );
        PublishedTarget target =
                new PublishedTarget("var-1", "ch-1");
        PublishTargetsStepResult pubResult = publishHandler.invoke(
                new PublishTargetsStepRequest(MERCHANT_ID, "prod-1", List.of(target)),
                forwardCall
        );
        assertThat(pubResult.publishedTargets()).containsExactly(target);

        publishHandler.compensate(new UnpublishTargetsUndo(MERCHANT_ID, "prod-1", List.of(target)), compCall);
        pricingHandler.compensate(new DeletePriceSetsUndo(MERCHANT_ID, List.of("ps-1")), compCall);
        inventoryHandler.compensate(new DiscontinueInventoryUndo(MERCHANT_ID, ACTOR_ID, List.of("inv-1")), compCall);
        createProductHandler.compensate(new DeleteProductUndo(MERCHANT_ID, "prod-1"), compCall);

        assertThat(dispatched).extracting(Object::getClass).containsExactly(
                CreateProductSetCommand.class,
                ReplaceProductMediaCommand.class,
                ReplaceProductDescriptionsCommand.class,
                ApplyProductStatusCommand.class,
                CreateVariantPriceSetsBatchCommand.class,
                CreateInventoryItemsBatchCommand.class,
                PublishProductTargetsCommand.class,
                UnpublishProductTargetsCommand.class,
                DeletePriceSetsBatchCommand.class,
                DiscontinueInventoryItemsBatchCommand.class,
                DeleteProductCommand.class
        );
    }

    @Test
    void invoke_assertionQueriesAndScopeMismatch_dispatchesQueriesOrThrowsSealedDomainException() {
        List<Query<?>> dispatched = new ArrayList<>();
        QueryBus queryBus = new QueryBus() {
            @Override
            public <R> R dispatch(Query<R> query) {
                dispatched.add(query);
                return null;
            }
        };

        StepCall call = stepCall(MERCHANT_ID, WorkflowPhase.FORWARD);
        AssertProductPublishableStepHandler publishableHandler = new AssertProductPublishableStepHandler(
                queryBus,
                injectIdMapper(new AssertProductPublishableWorkflowMapperImpl())
        );
        WorkflowUnit publishableAck = publishableHandler.invoke(
                new AssertProductPublishableStepRequest(MERCHANT_ID, "prod-ok"),
                call
        );
        assertThat(publishableAck).isEqualTo(WorkflowUnit.INSTANCE);
        assertThatThrownBy(() -> publishableHandler.invoke(
                new AssertProductPublishableStepRequest("other-merchant", "prod-ok"),
                call
        )).isInstanceOf(MerchandisingWorkflowException.class)
                .satisfies(ex -> {
                    MerchandisingWorkflowException domainEx = (MerchandisingWorkflowException) ex;
                    assertThat(domainEx.getMessageSource().code()).isEqualTo("merchandising.workflow.scope_mismatch");
                });

        AssertStockPathsStepHandler stockPathsHandler = new AssertStockPathsStepHandler(
                queryBus,
                injectIdMapper(new AssertStockPathsWorkflowMapperImpl())
        );
        WorkflowUnit stockAck = stockPathsHandler.invoke(
                new AssertStockPathsStepRequest(MERCHANT_ID, List.of("ch-ok"), List.of("SKU-1")),
                call
        );
        assertThat(stockAck).isEqualTo(WorkflowUnit.INSTANCE);
        assertThat(dispatched).extracting(Object::getClass).containsExactly(
                AssertProductPublishableQuery.class,
                AssertChannelStockPathsQuery.class
        );
    }

    @Test
    void publishAndUnpublishStepHandlers_mapDeltaTargets() {
        List<Command<?>> commands = new ArrayList<>();
        CommandBus commandBus = new CommandBus() {
            @Override
            @SuppressWarnings("unchecked")
            public <R> R dispatch(Command<R> command) {
                commands.add(command);
                if (command instanceof PublishProductTargetsCommand) {
                    return (R) new PublishProductTargetsResult(
                            List.of(
                                    new PublishProductTargetsResult.PublishedTarget("var-1", "ch-old"),
                                    new PublishProductTargetsResult.PublishedTarget("var-1", "ch-new")
                            ),
                            List.of(new PublishProductTargetsResult.PublishedTarget("var-1", "ch-new"))
                    );
                }
                if (command instanceof UnpublishProductTargetsCommand) {
                    return (R) new UnpublishProductTargetsResult(
                            List.of(new UnpublishProductTargetsResult.UnpublishedTarget("var-1", "ch-old"))
                    );
                }
                return null;
            }
        };

        StepCall call = stepCall(MERCHANT_ID, WorkflowPhase.FORWARD);

        PublishTargetsStepHandler publishHandler = new PublishTargetsStepHandler(
                commandBus,
                injectIdMapper(new PublishTargetsWorkflowMapperImpl()),
                injectIdMapper(new UnpublishTargetsWorkflowMapperImpl())
        );
        PublishTargetsStepResult publishResult = publishHandler.invoke(
                new PublishTargetsStepRequest(
                        MERCHANT_ID,
                        "prod-1",
                        List.of(
                                new PublishedTarget("var-1", "ch-old"),
                                new PublishedTarget("var-1", "ch-new")
                        )
                ),
                call
        );
        assertThat(publishResult.publishedTargets()).hasSize(2);
        assertThat(publishResult.newlyPublishedTargets()).containsExactly(
                new PublishedTarget("var-1", "ch-new")
        );

        UnpublishTargetsForwardStepHandler unpublishForwardHandler = new UnpublishTargetsForwardStepHandler(
                commandBus,
                injectIdMapper(new UnpublishTargetsForwardWorkflowMapperImpl()),
                injectIdMapper(new RepublishTargetsWorkflowMapperImpl())
        );
        UnpublishTargetsStepResult unpublishResult = unpublishForwardHandler.invoke(
                new UnpublishTargetsStepRequest(
                        MERCHANT_ID,
                        "prod-1",
                        List.of(
                                new PublishedTarget("var-1", "ch-old"),
                                new PublishedTarget("var-1", "ch-missing")
                        )
                ),
                call
        );
        assertThat(unpublishResult.unpublishedTargets()).containsExactly(
                new PublishedTarget("var-1", "ch-old")
        );
        PublishProductTargetsCommand forwardPublishCommand = (PublishProductTargetsCommand) commands.getFirst();
        assertThat(forwardPublishCommand.bypassStatusCheck()).isFalse();
    }

    @Test
    void updateVariantPricingAndInventoryHandlers_invokeAndCompensate_dispatchExpectedCommands() {
        List<Command<?>> commands = new ArrayList<>();
        CommandBus commandBus = new CommandBus() {
            @Override
            @SuppressWarnings("unchecked")
            public <R> R dispatch(Command<R> command) {
                commands.add(command);
                if (command instanceof UpdateVariantCommand) {
                    return (R) new UpdateVariantResult("prod-1", "var-1", "SKU-NEW", null, "ACTIVE", "SKU-OLD", null, false);
                }
                if (command instanceof UpsertVariantPricesBatchCommand) {
                    UpsertVariantPricesBatchResult.AssignedPair pair =
                            new UpsertVariantPricesBatchResult.AssignedPair("var-1", "SKU-NEW", "ps-1");
                    UpsertVariantPricesBatchResult.CompensationEntry entry =
                            new UpsertVariantPricesBatchResult.CompensationEntry(
                                    "var-1",
                                    "SKU-NEW",
                                    "ps-1",
                                    true,
                                    true,
                                    "price-1",
                                    null,
                                    null,
                                    null,
                                    null,
                                    null,
                                    null,
                                    List.of()
                            );
                    return (R) new UpsertVariantPricesBatchResult(List.of(pair), List.of(entry));
                }
                if (command instanceof AdjustInventoryItemsBatchCommand) {
                    return (R) new AdjustInventoryItemsBatchResult(List.of("inv-1"));
                }
                return null;
            }
        };
        List<Query<?>> queries = new ArrayList<>();
        QueryBus queryBus = new QueryBus() {
            @Override
            @SuppressWarnings("unchecked")
            public <R> R dispatch(Query<R> query) {
                queries.add(query);
                return (R) new AssertVariantUpdatableResult("prod-1", "var-1", "SKU-OLD", false, List.of("ch-1"));
            }
        };

        StepCall forwardCall = stepCall(MERCHANT_ID, WorkflowPhase.FORWARD);
        StepCall compCall = stepCall(MERCHANT_ID, WorkflowPhase.COMPENSATION);

        AssertVariantUpdatableStepHandler assertHandler = new AssertVariantUpdatableStepHandler(
                queryBus,
                injectIdMapper(new AssertVariantUpdatableWorkflowMapperImpl())
        );
        AssertVariantUpdatableStepResult asserted = assertHandler.invoke(
                new AssertVariantUpdatableStepRequest(MERCHANT_ID, "prod-1", "var-1", "SKU-NEW", null, null),
                forwardCall
        );
        assertThat(asserted.currentSku()).isEqualTo("SKU-OLD");
        assertThat(asserted.publishedSalesChannelIds()).containsExactly("ch-1");
        assertThat(queries).hasSize(1);
        assertThat(queries.getFirst()).isInstanceOf(AssertVariantUpdatableQuery.class);

        UpdateVariantStepHandler updateHandler = new UpdateVariantStepHandler(
                commandBus,
                injectIdMapper(new UpdateVariantWorkflowMapperImpl()),
                injectIdMapper(new RestoreVariantWorkflowMapperImpl())
        );
        UpdateVariantStepResult updated = updateHandler.invoke(
                new UpdateVariantStepRequest(MERCHANT_ID, "prod-1", "var-1", "SKU-NEW", null, true, null, null),
                forwardCall
        );
        assertThat(updated.previousSku()).isEqualTo("SKU-OLD");
        assertThat(updated.previousManageInventory()).isFalse();

        updateHandler.compensate(
                new RestoreVariantUndo(MERCHANT_ID, "prod-1", "var-1", "SKU-NEW", "SKU-OLD", null, false),
                compCall
        );

        UpsertVariantPricesStepHandler priceHandler = new UpsertVariantPricesStepHandler(
                commandBus,
                injectIdMapper(new UpsertVariantPricesWorkflowMapperImpl()),
                injectIdMapper(new RevertVariantPricesWorkflowMapperImpl())
        );
        UpsertVariantPricesStepResult priceResult = priceHandler.invoke(
                new UpsertVariantPricesStepRequest(
                        MERCHANT_ID,
                        "prod-1",
                        List.of(new UpsertVariantPricesStepRequest.PriceAssignmentLine(
                                "var-1",
                                "SKU-NEW",
                                "Retail",
                                "USD",
                                new BigDecimal("19.50"),
                                null,
                                null,
                                List.of()
                        ))
                ),
                forwardCall
        );
        assertThat(priceResult.pricePairs()).containsExactly(new PricePair("var-1", "SKU-NEW", "ps-1"));
        assertThat(priceResult.compensationEntries()).hasSize(1);

        priceHandler.compensate(
                new RevertVariantPricesUndo(MERCHANT_ID, priceResult.compensationEntries()),
                compCall
        );

        AdjustInventoryItemsStepHandler adjustHandler = new AdjustInventoryItemsStepHandler(
                commandBus,
                injectIdMapper(new AdjustInventoryItemsWorkflowMapperImpl())
        );
        AdjustInventoryItemsStepResult adjustResult = adjustHandler.invoke(
                new AdjustInventoryItemsStepRequest(
                        MERCHANT_ID,
                        ACTOR_ID,
                        List.of(new AdjustInventoryItemsStepRequest.AdjustLine("inv-1", null, null, null, 25, "CYCLE_COUNT"))
                ),
                forwardCall
        );
        assertThat(adjustResult.inventoryItemIds()).containsExactly("inv-1");

        assertThat(commands).hasSize(5);
        assertThat(commands.get(0)).isInstanceOf(UpdateVariantCommand.class);
        assertThat(commands.get(1)).isInstanceOf(RestoreVariantCommand.class);
        assertThat(commands.get(2)).isInstanceOf(UpsertVariantPricesBatchCommand.class);
        assertThat(commands.get(3)).isInstanceOf(RevertVariantPricesBatchCommand.class);
        assertThat(commands.get(4)).isInstanceOf(AdjustInventoryItemsBatchCommand.class);
        AdjustInventoryItemsBatchCommand adjustCmd = (AdjustInventoryItemsBatchCommand) commands.get(4);
        assertThat(adjustCmd.scopeId()).isEqualTo(MERCHANT_ID);
        assertThat(adjustCmd.lines().getFirst().reason()).isEqualTo(AdjustmentReason.CYCLE_COUNT);

        QueryBus productQueryBus = new QueryBus() {
            @Override
            @SuppressWarnings("unchecked")
            public <R> R dispatch(Query<R> query) {
                queries.add(query);
                return (R) new AssertProductUpdatableResult(
                        "prod-1",
                        "DRAFT",
                        List.of(new AssertProductUpdatableResult.VariantTrackingInfo("var-1", "SKU-1", false))
                );
            }
        };
        AssertProductUpdatableStepHandler assertProductStepHandler = new AssertProductUpdatableStepHandler(
                productQueryBus,
                injectIdMapper(new AssertProductUpdatableWorkflowMapperImpl())
        );
        AssertProductUpdatableStepResult assertedProduct = assertProductStepHandler.invoke(
                new AssertProductUpdatableStepRequest(MERCHANT_ID, "prod-1", "cat-1", "ACTIVE", null),
                forwardCall
        );
        assertThat(assertProductStepHandler.descriptor().operation().name())
                .isEqualTo("catalog.assert-product-updatable");
        assertThat(assertedProduct.currentStatus()).isEqualTo("DRAFT");
        assertThat(assertedProduct.variants())
                .containsExactly(new AssertProductUpdatableStepResult.VariantTrackingInfo("var-1", "SKU-1", false));
        assertThat(queries.getLast()).isInstanceOf(AssertProductUpdatableQuery.class);

        List<Command<?>> phase4Commands = new ArrayList<>();
        CommandBus phase4Bus = new CommandBus() {
            @Override
            @SuppressWarnings("unchecked")
            public <R> R dispatch(Command<R> command) {
                phase4Commands.add(command);
                if (command instanceof UpdateProductCommand) {
                    ProductBeforeSnapshot snapshot = new ProductBeforeSnapshot(
                            "Old Name",
                            "cat-old",
                            "NEW",
                            null,
                            "DRAFT",
                            "old-slug",
                            List.of(),
                            List.of(),
                            List.of()
                    );
                    return (R) new UpdateProductResult(
                            "prod-1",
                            "New Name",
                            "cat-new",
                            "NEW",
                            null,
                            "DRAFT",
                            "new-slug",
                            List.of(),
                            List.of(),
                            List.of(new UpdateProductResult.VariantRef("var-1", "SKU-1")),
                            snapshot,
                            List.of("var-removed")
                    );
                }
                if (command instanceof UnpublishProductTargetsCommand) {
                    return (R) new UnpublishProductTargetsResult(
                            List.of(new UnpublishProductTargetsResult.UnpublishedTarget("var-1", "ch-old"))
                    );
                }
                return null;
            }
        };

        UpdateProductStepHandler updateProductHandler = new UpdateProductStepHandler(
                phase4Bus,
                injectIdMapper(new UpdateProductWorkflowMapperImpl()),
                injectIdMapper(new RestoreProductSnapshotWorkflowMapperImpl())
        );
        UpdateProductStepResult updatedProduct = updateProductHandler.invoke(
                new UpdateProductStepRequest(
                        MERCHANT_ID,
                        "prod-1",
                        null,
                        new UpdateSellableProductInput.ProductInput(
                                "New Name",
                                "cat-new",
                                "NEW",
                                null,
                                "new-slug",
                                "ACTIVE",
                                new UpdateSellableProductInput.VariantSyncInput("LEAVE_AS_IS", List.of(), List.of())
                        )
                ),
                forwardCall
        );
        assertThat(updatedProduct.beforeSnapshot()).isNotNull();
        assertThat(updatedProduct.beforeSnapshot().name()).isEqualTo("Old Name");
        assertThat(updatedProduct.pendingRemovedVariantIds()).containsExactly("var-removed");
        UpdateProductCommand dispatchedUpdate = (UpdateProductCommand) phase4Commands.getFirst();
        assertThat(dispatchedUpdate.deferVariantDeletion()).isTrue();

        updateProductHandler.compensate(
                new RestoreProductSnapshotUndo(
                        MERCHANT_ID,
                        "prod-1",
                        "New Name",
                        "cat-new",
                        "new-slug",
                        updatedProduct.beforeSnapshot()
                ),
                compCall
        );

        UnpublishTargetsForwardStepHandler unpublishCompHandler = new UnpublishTargetsForwardStepHandler(
                phase4Bus,
                injectIdMapper(new UnpublishTargetsForwardWorkflowMapperImpl()),
                injectIdMapper(new RepublishTargetsWorkflowMapperImpl())
        );
        unpublishCompHandler.compensate(
                new RepublishTargetsUndo(MERCHANT_ID, "prod-1", List.of(new PublishedTarget("var-1", "ch-old"))),
                compCall
        );

        FinalizeRemovedVariantsStepHandler finalizeHandler = new FinalizeRemovedVariantsStepHandler(
                phase4Bus,
                injectIdMapper(new FinalizeRemovedVariantsWorkflowMapperImpl())
        );
        finalizeHandler.invoke(
                new FinalizeRemovedVariantsStepRequest(MERCHANT_ID, "prod-1", List.of("var-removed")),
                forwardCall
        );

        assertThat(phase4Commands).hasSize(4);
        assertThat(phase4Commands.get(1)).isInstanceOf(RestoreProductSnapshotCommand.class);
        assertThat(phase4Commands.get(2)).isInstanceOf(PublishProductTargetsCommand.class);
        PublishProductTargetsCommand republishCommand = (PublishProductTargetsCommand) phase4Commands.get(2);
        assertThat(republishCommand.bypassStatusCheck()).isTrue();
        assertThat(phase4Commands.get(3)).isInstanceOf(FinalizeRemovedVariantsCommand.class);
    }

    private static StepCall stepCall(String scope, WorkflowPhase phase) {
        return new StepCall(
                scope,
                "exec-1",
                "node-1",
                "exec-1:node-1",
                "att-1",
                1,
                phase,
                "create-sellable-product",
                1,
                1
        );
    }

    private static <T> T injectIdMapper(T mapper) {
        IdMapper idMapper = new IdMapper(new UuidGenerator());
        Class<?> current = mapper.getClass();
        while (current != null) {
            for (Field field : current.getDeclaredFields()) {
                if (field.getType().equals(IdMapper.class)) {
                    try {
                        field.setAccessible(true);
                        field.set(mapper, idMapper);
                    } catch (IllegalAccessException exception) {
                        throw new IllegalStateException(exception);
                    }
                }
            }
            current = current.getSuperclass();
        }
        return mapper;
    }
}
