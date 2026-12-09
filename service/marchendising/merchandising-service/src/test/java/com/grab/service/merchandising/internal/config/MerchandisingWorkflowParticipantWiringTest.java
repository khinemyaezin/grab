package com.grab.service.merchandising.internal.config;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.event.DomainEventProducer;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateSellableProductStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.shared.SharedSellableProductStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateSellableProductStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateProductVariantStepDescriptors;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.ApplyProductStatusStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.AssertProductPublishableStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.AssertProductUpdatableStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.AssertVariantUpdatableStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.CreateProductSetStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.PublishTargetsStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.ReplaceProductDescriptionsStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.ReplaceProductMediaStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.UnpublishTargetsForwardStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.UpdateProductDescriptionsStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.UpdateProductMediaStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.UpdateProductStatusStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.UpdateProductStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.UpdateVariantStepHandler;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.ApplyProductStatusWorkflowMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.AssertProductPublishableWorkflowMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.AssertProductUpdatableWorkflowMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.AssertVariantUpdatableWorkflowMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.CreateProductSetWorkflowMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.DeleteProductWorkflowMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.PublishTargetsWorkflowMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.ReplaceProductDescriptionsWorkflowMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.ReplaceProductMediaWorkflowMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.RestoreVariantWorkflowMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.UnpublishTargetsForwardWorkflowMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.UnpublishTargetsWorkflowMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.UpdateProductWorkflowMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.workflow.mapper.UpdateVariantWorkflowMapper;
import com.grab.service.merchandising.catalog.internal.config.CatalogWorkflowParticipantConfig;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.AdjustInventoryItemsStepHandler;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.AssertStockPathsStepHandler;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.CreateInventoryItemsStepHandler;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.SyncInventoryItemsStepHandler;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.mapper.AdjustInventoryItemsWorkflowMapper;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.mapper.AssertStockPathsWorkflowMapper;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.mapper.CreateInventoryItemsWorkflowMapper;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.mapper.DiscontinueInventoryItemsWorkflowMapper;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.mapper.SyncInventoryItemsWorkflowMapper;
import com.grab.service.merchandising.inventory.internal.config.InventoryWorkflowParticipantConfig;
import com.grab.service.merchandising.pricing.internal.adapter.inbound.workflow.CreateVariantPriceSetsStepHandler;
import com.grab.service.merchandising.pricing.internal.adapter.inbound.workflow.UpsertVariantPricesStepHandler;
import com.grab.service.merchandising.pricing.internal.adapter.inbound.workflow.mapper.CreateVariantPriceSetsWorkflowMapper;
import com.grab.service.merchandising.pricing.internal.adapter.inbound.workflow.mapper.DeletePriceSetsWorkflowMapper;
import com.grab.service.merchandising.pricing.internal.adapter.inbound.workflow.mapper.RevertVariantPricesWorkflowMapper;
import com.grab.service.merchandising.pricing.internal.adapter.inbound.workflow.mapper.UpsertVariantPricesWorkflowMapper;
import com.grab.service.merchandising.pricing.internal.config.PricingWorkflowParticipantConfig;
import com.grab.workflow.infrastructure.participant.WorkflowStepDispatchExecutor;
import com.grab.workflow.infrastructure.participant.WorkflowStepDispatchListener;
import com.grab.workflow.infrastructure.serialization.JacksonWorkflowPayloadCodec;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.participant.handler.WorkflowStepHandler;
import io.workflow.domain.participant.receipt.WorkflowStepReceiptRepository;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Clock;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class MerchandisingWorkflowParticipantWiringTest {

    @Test
    void participantExecutors_registerAllHandlersAndExpectedOperations() {
        CommandBus commandBus = mock(CommandBus.class);
        QueryBus queryBus = mock(QueryBus.class);
        PlatformTransactionManager txManager = mock(PlatformTransactionManager.class);
        WorkflowStepReceiptRepository receiptRepository = mock(WorkflowStepReceiptRepository.class);
        DomainEventProducer eventProducer = mock(DomainEventProducer.class);
        MerchandisingWorkflowParticipantConfig sharedConfig = new MerchandisingWorkflowParticipantConfig();
        JacksonWorkflowPayloadCodec payloadCodec = sharedConfig.merchandisingWorkflowPayloadCodec();
        Clock clock = sharedConfig.merchandisingWorkflowClock();

        CreateProductSetStepHandler createProductSet = new CreateProductSetStepHandler(
                commandBus,
                mock(CreateProductSetWorkflowMapper.class),
                mock(DeleteProductWorkflowMapper.class)
        );
        ReplaceProductMediaStepHandler replaceMedia = new ReplaceProductMediaStepHandler(
                commandBus,
                mock(ReplaceProductMediaWorkflowMapper.class)
        );
        ReplaceProductDescriptionsStepHandler replaceDescriptions = new ReplaceProductDescriptionsStepHandler(
                commandBus,
                mock(ReplaceProductDescriptionsWorkflowMapper.class)
        );
        ApplyProductStatusStepHandler applyStatus = new ApplyProductStatusStepHandler(
                commandBus,
                mock(ApplyProductStatusWorkflowMapper.class)
        );
        AssertProductPublishableStepHandler assertPublishable = new AssertProductPublishableStepHandler(
                queryBus,
                mock(AssertProductPublishableWorkflowMapper.class)
        );
        PublishTargetsStepHandler publishTargets = new PublishTargetsStepHandler(
                commandBus,
                mock(PublishTargetsWorkflowMapper.class),
                mock(UnpublishTargetsWorkflowMapper.class)
        );
        UpdateProductStepHandler updateProduct = new UpdateProductStepHandler(
                commandBus,
                mock(UpdateProductWorkflowMapper.class)
        );
        UpdateProductMediaStepHandler updateMedia = new UpdateProductMediaStepHandler(
                commandBus,
                mock(ReplaceProductMediaWorkflowMapper.class)
        );
        UpdateProductDescriptionsStepHandler updateDescriptions = new UpdateProductDescriptionsStepHandler(
                commandBus,
                mock(ReplaceProductDescriptionsWorkflowMapper.class)
        );
        UpdateProductStatusStepHandler updateStatus = new UpdateProductStatusStepHandler(
                commandBus,
                mock(ApplyProductStatusWorkflowMapper.class)
        );
        UnpublishTargetsForwardStepHandler unpublishTargetsForward = new UnpublishTargetsForwardStepHandler(
                commandBus,
                mock(UnpublishTargetsForwardWorkflowMapper.class)
        );
        AssertProductUpdatableStepHandler assertProductUpdatable = new AssertProductUpdatableStepHandler(
                queryBus,
                mock(AssertProductUpdatableWorkflowMapper.class)
        );
        AssertVariantUpdatableStepHandler assertVariantUpdatable = new AssertVariantUpdatableStepHandler(
                queryBus,
                mock(AssertVariantUpdatableWorkflowMapper.class)
        );
        UpdateVariantStepHandler updateVariant = new UpdateVariantStepHandler(
                commandBus,
                mock(UpdateVariantWorkflowMapper.class),
                mock(RestoreVariantWorkflowMapper.class)
        );

        CatalogWorkflowParticipantConfig catalogConfig = new CatalogWorkflowParticipantConfig();
        WorkflowStepDispatchExecutor catalogExecutor = catalogConfig.catalogWorkflowStepDispatchExecutor(
                createProductSet,
                replaceMedia,
                replaceDescriptions,
                applyStatus,
                assertPublishable,
                publishTargets,
                updateProduct,
                updateMedia,
                updateDescriptions,
                updateStatus,
                unpublishTargetsForward,
                assertProductUpdatable,
                assertVariantUpdatable,
                updateVariant,
                txManager,
                receiptRepository,
                eventProducer,
                payloadCodec,
                clock
        );

        CreateVariantPriceSetsStepHandler createPriceSets = new CreateVariantPriceSetsStepHandler(
                commandBus,
                mock(CreateVariantPriceSetsWorkflowMapper.class),
                mock(DeletePriceSetsWorkflowMapper.class)
        );
        UpsertVariantPricesStepHandler upsertVariantPrices = new UpsertVariantPricesStepHandler(
                commandBus,
                mock(UpsertVariantPricesWorkflowMapper.class),
                mock(RevertVariantPricesWorkflowMapper.class)
        );
        PricingWorkflowParticipantConfig pricingConfig = new PricingWorkflowParticipantConfig();
        WorkflowStepDispatchExecutor pricingExecutor = pricingConfig.pricingWorkflowStepDispatchExecutor(
                createPriceSets,
                upsertVariantPrices,
                txManager,
                receiptRepository,
                eventProducer,
                payloadCodec,
                clock
        );

        CreateInventoryItemsStepHandler createItems = new CreateInventoryItemsStepHandler(
                commandBus,
                mock(CreateInventoryItemsWorkflowMapper.class),
                mock(DiscontinueInventoryItemsWorkflowMapper.class)
        );
        AssertStockPathsStepHandler assertStockPaths = new AssertStockPathsStepHandler(
                queryBus,
                mock(AssertStockPathsWorkflowMapper.class)
        );
        AdjustInventoryItemsStepHandler adjustItems = new AdjustInventoryItemsStepHandler(
                commandBus,
                mock(AdjustInventoryItemsWorkflowMapper.class)
        );
        SyncInventoryItemsStepHandler syncItems = new SyncInventoryItemsStepHandler(
                commandBus,
                mock(SyncInventoryItemsWorkflowMapper.class)
        );
        InventoryWorkflowParticipantConfig inventoryConfig = new InventoryWorkflowParticipantConfig();
        WorkflowStepDispatchExecutor inventoryExecutor = inventoryConfig.inventoryWorkflowStepDispatchExecutor(
                createItems,
                assertStockPaths,
                adjustItems,
                syncItems,
                txManager,
                receiptRepository,
                eventProducer,
                payloadCodec,
                clock
        );

        List<WorkflowStepDispatchExecutor> executors = List.of(
                catalogExecutor,
                pricingExecutor,
                inventoryExecutor
        );
        WorkflowStepDispatchListener listener = sharedConfig.merchandisingWorkflowStepDispatchListener(executors);
        assertThat(listener).isNotNull();

        assertThat(catalogExecutor.owns(CreateSellableProductStepDescriptors.OP_CREATE_PRODUCT_SET, WorkflowPhase.FORWARD)).isTrue();
        assertThat(catalogExecutor.owns(CreateSellableProductStepDescriptors.OP_DELETE_PRODUCT, WorkflowPhase.COMPENSATION)).isTrue();
        assertThat(catalogExecutor.owns(CreateSellableProductStepDescriptors.OP_REPLACE_MEDIA, WorkflowPhase.FORWARD)).isTrue();
        assertThat(catalogExecutor.owns(CreateSellableProductStepDescriptors.OP_REPLACE_DESCRIPTIONS, WorkflowPhase.FORWARD)).isTrue();
        assertThat(catalogExecutor.owns(CreateSellableProductStepDescriptors.OP_APPLY_STATUS, WorkflowPhase.FORWARD)).isTrue();
        assertThat(catalogExecutor.owns(SharedSellableProductStepDescriptors.OP_ASSERT_PRODUCT_PUBLISHABLE, WorkflowPhase.FORWARD)).isTrue();
        assertThat(catalogExecutor.owns(SharedSellableProductStepDescriptors.OP_PUBLISH_TARGETS, WorkflowPhase.FORWARD)).isTrue();
        assertThat(catalogExecutor.owns(SharedSellableProductStepDescriptors.OP_UNPUBLISH_TARGETS, WorkflowPhase.COMPENSATION)).isTrue();
        assertThat(catalogExecutor.owns(UpdateSellableProductStepDescriptors.OP_UPDATE_PRODUCT, WorkflowPhase.FORWARD)).isTrue();
        assertThat(catalogExecutor.owns(UpdateSellableProductStepDescriptors.OP_UPDATE_MEDIA, WorkflowPhase.FORWARD)).isTrue();
        assertThat(catalogExecutor.owns(UpdateSellableProductStepDescriptors.OP_UPDATE_DESCRIPTIONS, WorkflowPhase.FORWARD)).isTrue();
        assertThat(catalogExecutor.owns(UpdateSellableProductStepDescriptors.OP_UPDATE_STATUS, WorkflowPhase.FORWARD)).isTrue();
        assertThat(catalogExecutor.owns(UpdateSellableProductStepDescriptors.OP_UNPUBLISH_TARGETS_FORWARD, WorkflowPhase.FORWARD)).isTrue();
        assertThat(catalogExecutor.owns(UpdateSellableProductStepDescriptors.OP_ASSERT_PRODUCT_UPDATABLE, WorkflowPhase.FORWARD)).isTrue();
        assertThat(catalogExecutor.owns(UpdateProductVariantStepDescriptors.OP_ASSERT_VARIANT_UPDATABLE, WorkflowPhase.FORWARD)).isTrue();
        assertThat(catalogExecutor.owns(UpdateProductVariantStepDescriptors.OP_UPDATE_VARIANT, WorkflowPhase.FORWARD)).isTrue();
        assertThat(catalogExecutor.owns(UpdateProductVariantStepDescriptors.OP_RESTORE_VARIANT, WorkflowPhase.COMPENSATION)).isTrue();

        assertThat(pricingExecutor.owns(CreateSellableProductStepDescriptors.OP_CREATE_VARIANT_PRICE_SETS, WorkflowPhase.FORWARD)).isTrue();
        assertThat(pricingExecutor.owns(CreateSellableProductStepDescriptors.OP_DELETE_PRICE_SETS, WorkflowPhase.COMPENSATION)).isTrue();
        assertThat(pricingExecutor.owns(SharedSellableProductStepDescriptors.OP_UPSERT_VARIANT_PRICES, WorkflowPhase.FORWARD)).isTrue();
        assertThat(pricingExecutor.owns(SharedSellableProductStepDescriptors.OP_REVERT_VARIANT_PRICES, WorkflowPhase.COMPENSATION)).isTrue();

        assertThat(inventoryExecutor.owns(CreateSellableProductStepDescriptors.OP_CREATE_INVENTORY_ITEMS, WorkflowPhase.FORWARD)).isTrue();
        assertThat(inventoryExecutor.owns(CreateSellableProductStepDescriptors.OP_DISCONTINUE_INVENTORY_ITEMS, WorkflowPhase.COMPENSATION)).isTrue();
        assertThat(inventoryExecutor.owns(SharedSellableProductStepDescriptors.OP_ASSERT_STOCK_PATHS, WorkflowPhase.FORWARD)).isTrue();
        assertThat(inventoryExecutor.owns(SharedSellableProductStepDescriptors.OP_ADJUST_INVENTORY_ITEMS, WorkflowPhase.FORWARD)).isTrue();
        assertThat(inventoryExecutor.owns(SharedSellableProductStepDescriptors.OP_SYNC_INVENTORY_ITEMS, WorkflowPhase.FORWARD)).isTrue();

        Set<String> registeredForwardOps = new HashSet<>();
        registeredForwardOps.addAll(catalogExecutor.forwardOperations());
        registeredForwardOps.addAll(pricingExecutor.forwardOperations());
        registeredForwardOps.addAll(inventoryExecutor.forwardOperations());

        ClassFileImporter importer = new ClassFileImporter();
        ImportOption excludeTests = new ImportOption.DoNotIncludeTests();
        JavaClasses productionClasses = importer
                .withImportOption(excludeTests)
                .importPackages("com.grab.service.merchandising");
        int handlerCount = 0;
        for (JavaClass javaClass : productionClasses) {
            if (!javaClass.isAssignableTo(WorkflowStepHandler.class)) {
                continue;
            }
            if (javaClass.isInterface()) {
                continue;
            }
            handlerCount++;
        }
        assertThat(registeredForwardOps).hasSize(handlerCount);
    }
}
