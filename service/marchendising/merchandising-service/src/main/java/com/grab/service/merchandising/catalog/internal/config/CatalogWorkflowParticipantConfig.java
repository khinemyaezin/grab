package com.grab.service.merchandising.catalog.internal.config;

import com.grab.framework.event.DomainEventProducer;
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
import com.grab.workflow.infrastructure.participant.WorkflowStepDispatchExecutor;
import com.grab.workflow.infrastructure.serialization.JacksonWorkflowPayloadCodec;
import io.workflow.domain.participant.handler.WorkflowStepHandler;
import io.workflow.domain.participant.receipt.WorkflowStepReceiptRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Clock;
import java.util.List;

@Configuration(proxyBeanMethods = false)
public class CatalogWorkflowParticipantConfig {

    @Bean("catalogWorkflowStepDispatchExecutor")
    public WorkflowStepDispatchExecutor catalogWorkflowStepDispatchExecutor(
            CreateProductSetStepHandler createProductSet,
            ReplaceProductMediaStepHandler replaceMedia,
            ReplaceProductDescriptionsStepHandler replaceDescriptions,
            ApplyProductStatusStepHandler applyStatus,
            AssertProductPublishableStepHandler assertPublishable,
            PublishTargetsStepHandler publishTargets,
            UpdateProductStepHandler updateProduct,
            UpdateProductMediaStepHandler updateMedia,
            UpdateProductDescriptionsStepHandler updateDescriptions,
            UpdateProductStatusStepHandler updateStatus,
            UnpublishTargetsForwardStepHandler unpublishTargetsForward,
            AssertProductUpdatableStepHandler assertProductUpdatable,
            AssertVariantUpdatableStepHandler assertVariantUpdatable,
            UpdateVariantStepHandler updateVariant,
            @Qualifier("catalogTransactionManager") PlatformTransactionManager transactionManager,
            @Qualifier("catalogWorkflowStepReceiptRepository") WorkflowStepReceiptRepository receiptRepository,
            @Qualifier("catalogDomainEventProducer") DomainEventProducer domainEventProducer,
            @Qualifier("merchandisingWorkflowPayloadCodec") JacksonWorkflowPayloadCodec payloadCodec,
            @Qualifier("merchandisingWorkflowClock") Clock clock
    ) {
        List<WorkflowStepHandler<?, ?>> handlers = List.of(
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
                updateVariant
        );
        return new WorkflowStepDispatchExecutor(
                "catalog",
                handlers,
                transactionManager,
                receiptRepository,
                domainEventProducer,
                payloadCodec,
                clock
        );
    }
}
