package com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.contract.event.workflow.sellableproduct.shared.SharedSellableProductStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.shared.SyncInventoryItemsStepRequest;
import com.grab.service.contract.event.workflow.sellableproduct.shared.SyncInventoryItemsStepResult;
import com.grab.service.merchandising.internal.error.MerchandisingWorkflowException;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.workflow.mapper.SyncInventoryItemsWorkflowMapper;
import com.inventory.application.model.write.AdjustStockCommand;
import com.inventory.application.model.write.CreateInventoryItemsBatchCommand;
import com.inventory.application.model.write.CreateInventoryItemsBatchResult;
import com.inventory.application.model.write.InventoryItemResult;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.participant.handler.StepCall;
import io.workflow.domain.participant.handler.WorkflowStepHandler;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Component
public final class SyncInventoryItemsStepHandler
        implements WorkflowStepHandler<SyncInventoryItemsStepRequest, SyncInventoryItemsStepResult> {

    private static final Logger log = Loggers.getLogger(SyncInventoryItemsStepHandler.class);
    private static final String MODULE = "inventory";
    private static final String OP_CREATE = "CREATE";
    private static final String OP_ADJUST = "ADJUST";

    private final CommandBus commandBus;
    private final SyncInventoryItemsWorkflowMapper mapper;

    public SyncInventoryItemsStepHandler(
            @Qualifier("merchandisingCommandBus") CommandBus commandBus,
            SyncInventoryItemsWorkflowMapper mapper
    ) {
        this.commandBus = Objects.requireNonNull(commandBus, "commandBus");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
    }

    @Override
    public WorkflowStepDescriptor<SyncInventoryItemsStepRequest, SyncInventoryItemsStepResult, ?> descriptor() {
        return SharedSellableProductStepDescriptors.SYNC_INVENTORY_ITEMS;
    }

    @Override
    public SyncInventoryItemsStepResult invoke(SyncInventoryItemsStepRequest request, StepCall call) {
        String callerScope = call.callerScope();
        String merchantId = request.merchantId();
        MerchandisingWorkflowException.requireMatchingScope(MODULE, callerScope, merchantId);
        String executionId = call.executionId();
        log.info("Dispatching inventory sync-items workflow step executionId={}", executionId);
        String actorId = request.actorId();
        List<SyncInventoryItemsStepRequest.SyncInventoryLine> lines = request.lines();
        List<SyncInventoryItemsStepRequest.SyncInventoryLine> createLines = new ArrayList<>();
        List<SyncInventoryItemsStepRequest.SyncInventoryLine> adjustLines = new ArrayList<>();
        if (lines != null) {
            for (SyncInventoryItemsStepRequest.SyncInventoryLine line : lines) {
                String op = line.op();
                boolean isCreate = OP_CREATE.equalsIgnoreCase(op) || (op == null && line.create() != null);
                boolean isAdjust = OP_ADJUST.equalsIgnoreCase(op) || (op == null && line.adjust() != null);
                if (isCreate) {
                    createLines.add(line);
                } else if (isAdjust) {
                    adjustLines.add(line);
                }
            }
        }
        List<String> itemIds = new ArrayList<>();
        if (!createLines.isEmpty()) {
            CreateInventoryItemsBatchCommand createCommand = mapper.toCreateBatchCommand(
                    merchantId,
                    actorId,
                    List.copyOf(createLines)
            );
            CreateInventoryItemsBatchResult created = commandBus.dispatch(createCommand);
            if (created != null && created.inventoryItemIds() != null) {
                itemIds.addAll(created.inventoryItemIds());
            }
        }
        for (SyncInventoryItemsStepRequest.SyncInventoryLine adjustLine : adjustLines) {
            AdjustStockCommand adjustCommand = mapper.toAdjustStockCommand(merchantId, actorId, adjustLine);
            InventoryItemResult adjusted = commandBus.dispatch(adjustCommand);
            if (adjusted != null && adjusted.id() != null) {
                itemIds.add(adjusted.id());
            }
        }
        return new SyncInventoryItemsStepResult(List.copyOf(itemIds));
    }
}
