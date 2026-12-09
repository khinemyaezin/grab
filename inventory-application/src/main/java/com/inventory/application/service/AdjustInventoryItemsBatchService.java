package com.inventory.application.service;

import com.grab.framework.id.Id;
import com.inventory.application.model.write.AdjustInventoryItemsBatchCommand;
import com.inventory.application.model.write.AdjustInventoryItemsBatchResult;
import com.inventory.application.model.write.AdjustStockCommand;
import com.inventory.application.model.write.InventoryItemResult;
import com.inventory.application.port.inbound.AdjustInventoryItemsBatchUseCase;
import com.inventory.application.port.inbound.AdjustStockUseCase;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class AdjustInventoryItemsBatchService implements AdjustInventoryItemsBatchUseCase {

    private final AdjustStockUseCase adjustStockUseCase;

    public AdjustInventoryItemsBatchService(AdjustStockUseCase adjustStockUseCase) {
        this.adjustStockUseCase = Objects.requireNonNull(adjustStockUseCase, "adjustStockUseCase");
    }

    @Override
    public AdjustInventoryItemsBatchResult execute(AdjustInventoryItemsBatchCommand command) {
        Id actorId = command.actorId();
        String scopeKey = command.scopeKey();
        String scopeId = command.scopeId();
        List<AdjustInventoryItemsBatchCommand.Line> lines = command.lines();
        List<String> adjustedIds = new ArrayList<>();
        if (lines != null) {
            for (AdjustInventoryItemsBatchCommand.Line line : lines) {
                AdjustStockCommand singleCommand = new AdjustStockCommand(
                        line.inventoryItemId(),
                        line.newOnHandQuantity(),
                        line.reason(),
                        actorId,
                        scopeKey,
                        scopeId
                );
                InventoryItemResult adjusted = adjustStockUseCase.execute(singleCommand);
                if (adjusted != null && adjusted.id() != null) {
                    adjustedIds.add(adjusted.id());
                }
            }
        }
        return new AdjustInventoryItemsBatchResult(List.copyOf(adjustedIds));
    }
}
