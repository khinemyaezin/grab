package com.grab.service.merchandising.pricing.internal.config;

import com.grab.framework.event.DomainEventProducer;
import com.grab.service.merchandising.pricing.internal.adapter.inbound.workflow.CreateVariantPriceSetsStepHandler;
import com.grab.service.merchandising.pricing.internal.adapter.inbound.workflow.UpsertVariantPricesStepHandler;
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
public class PricingWorkflowParticipantConfig {

    @Bean("pricingWorkflowStepDispatchExecutor")
    public WorkflowStepDispatchExecutor pricingWorkflowStepDispatchExecutor(
            CreateVariantPriceSetsStepHandler createPriceSets,
            UpsertVariantPricesStepHandler upsertVariantPrices,
            @Qualifier("pricingTransactionManager") PlatformTransactionManager transactionManager,
            @Qualifier("pricingWorkflowStepReceiptRepository") WorkflowStepReceiptRepository receiptRepository,
            @Qualifier("pricingDomainEventProducer") DomainEventProducer domainEventProducer,
            @Qualifier("merchandisingWorkflowPayloadCodec") JacksonWorkflowPayloadCodec payloadCodec,
            @Qualifier("merchandisingWorkflowClock") Clock clock
    ) {
        List<WorkflowStepHandler<?, ?>> handlers = List.of(
                createPriceSets,
                upsertVariantPrices
        );
        return new WorkflowStepDispatchExecutor(
                "pricing",
                handlers,
                transactionManager,
                receiptRepository,
                domainEventProducer,
                payloadCodec,
                clock
        );
    }
}
