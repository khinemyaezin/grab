package com.grab.service.merchandising.internal.workflow;

import com.catalog.application.model.read.AssertProductPublishableQuery;
import com.catalog.application.model.write.ApplyProductStatusCommand;
import com.catalog.application.model.write.CreateProductSetCommand;
import com.catalog.application.model.write.CreateProductSetResult;
import com.catalog.application.model.write.DeleteProductCommand;
import com.catalog.application.model.write.PublishProductTargetsCommand;
import com.catalog.application.model.write.PublishProductTargetsResult;
import com.catalog.application.model.write.ReplaceProductDescriptionsCommand;
import com.catalog.application.model.write.ReplaceProductMediaCommand;
import com.catalog.application.model.write.UnpublishProductTargetsCommand;
import com.catalog.application.model.write.UnpublishProductTargetsResult;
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
import com.grab.service.contract.event.workflow.sellableproduct.shared.ResolvedVariant;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UnpublishTargetsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UnpublishTargetsStepResult;
import com.grab.service.contract.event.workflow.sellableproduct.shared.UnpublishTargetsUndo;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.ApplyProductStatusStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.AssertProductPublishableStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.CreateProductSetStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.PublishTargetsStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.ReplaceProductDescriptionsStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.ReplaceProductMediaStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.UnpublishTargetsForwardStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.ApplyProductStatusWorkflowMapperImpl;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.AssertProductPublishableWorkflowMapperImpl;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.CreateProductSetWorkflowMapperImpl;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.DeleteProductWorkflowMapperImpl;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.PublishTargetsWorkflowMapperImpl;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.ReplaceProductDescriptionsWorkflowMapperImpl;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.ReplaceProductMediaWorkflowMapperImpl;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.UnpublishTargetsForwardWorkflowMapperImpl;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.UnpublishTargetsWorkflowMapperImpl;
import com.grab.service.merchandising.internal.error.MerchandisingWorkflowException;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.AssertStockPathsStepHandler;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.CreateInventoryItemsStepHandler;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.mapper.AssertStockPathsWorkflowMapperImpl;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.mapper.CreateInventoryItemsWorkflowMapperImpl;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.mapper.DiscontinueInventoryItemsWorkflowMapperImpl;
import com.grab.service.merchandising.pricing.internal.adapter.inbound.workflow.CreateVariantPriceSetsStepHandler;
import com.grab.service.merchandising.pricing.internal.adapter.inbound.workflow.mapper.CreateVariantPriceSetsWorkflowMapperImpl;
import com.grab.service.merchandising.pricing.internal.adapter.inbound.workflow.mapper.DeletePriceSetsWorkflowMapperImpl;
import com.inventory.application.model.read.AssertChannelStockPathsQuery;
import com.inventory.application.model.write.CreateInventoryItemsBatchCommand;
import com.inventory.application.model.write.CreateInventoryItemsBatchResult;
import com.inventory.application.model.write.DiscontinueInventoryItemsBatchCommand;
import com.pricing.application.model.write.CreateVariantPriceSetsBatchCommand;
import com.pricing.application.model.write.CreateVariantPriceSetsBatchResult;
import com.pricing.application.model.write.DeletePriceSetsBatchCommand;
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
                        "Shirt", "cat-1", "NEW", "shirt", "DRAFT",
                        List.of(new CreateSellableProductInput.VariantInput("SKU-1", List.of(), true))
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
        CommandBus commandBus = new CommandBus() {
            @Override
            @SuppressWarnings("unchecked")
            public <R> R dispatch(Command<R> command) {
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
                injectIdMapper(new UnpublishTargetsForwardWorkflowMapperImpl())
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
