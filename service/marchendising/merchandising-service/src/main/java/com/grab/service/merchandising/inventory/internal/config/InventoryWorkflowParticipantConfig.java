package com.grab.service.merchandising.inventory.internal.config;

import com.grab.framework.event.DomainEventProducer;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.AdjustInventoryItemsStepHandler;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.AssertStockPathsStepHandler;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.CreateInventoryItemsStepHandler;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.SyncInventoryItemsStepHandler;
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
public class InventoryWorkflowParticipantConfig {

    @Bean("inventoryWorkflowStepDispatchExecutor")
    public WorkflowStepDispatchExecutor inventoryWorkflowStepDispatchExecutor(
            CreateInventoryItemsStepHandler createItems,
            AssertStockPathsStepHandler assertStockPaths,
            AdjustInventoryItemsStepHandler adjustItems,
            SyncInventoryItemsStepHandler syncItems,
            @Qualifier("inventoryTransactionManager") PlatformTransactionManager transactionManager,
            @Qualifier("inventoryWorkflowStepReceiptRepository") WorkflowStepReceiptRepository receiptRepository,
            @Qualifier("inventoryDomainEventProducer") DomainEventProducer domainEventProducer,
            @Qualifier("merchandisingWorkflowPayloadCodec") JacksonWorkflowPayloadCodec payloadCodec,
            @Qualifier("merchandisingWorkflowClock") Clock clock
    ) {
        List<WorkflowStepHandler<?, ?>> handlers = List.of(
                createItems,
                assertStockPaths,
                adjustItems,
                syncItems
        );
        return new WorkflowStepDispatchExecutor(
                "inventory",
                handlers,
                transactionManager,
                receiptRepository,
                domainEventProducer,
                payloadCodec,
                clock
        );
    }
}
