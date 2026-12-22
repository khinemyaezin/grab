package com.inventory.application.service;

import com.grab.framework.id.Id;
import com.inventory.application.model.write.AdjustInventoryItemsBatchCommand;
import com.inventory.application.model.write.AdjustInventoryItemsBatchResult;
import com.inventory.application.model.write.AdjustStockCommand;
import com.inventory.application.model.write.CreateInventoryCommand;
import com.inventory.application.model.write.InventoryItemResult;
import com.inventory.application.port.inbound.AdjustInventoryItemsBatchUseCase;
import com.inventory.application.port.inbound.AdjustStockUseCase;
import com.inventory.application.port.inbound.CreateInventoryUseCase;
import com.inventory.domain.aggregate.InventoryItem;
import com.inventory.domain.port.outbound.InventoryRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class AdjustInventoryItemsBatchService implements AdjustInventoryItemsBatchUseCase {

    private final AdjustStockUseCase adjustStockUseCase;
    private final CreateInventoryUseCase createInventoryUseCase;
    private final InventoryRepository inventoryRepository;

    public AdjustInventoryItemsBatchService(
            AdjustStockUseCase adjustStockUseCase,
            CreateInventoryUseCase createInventoryUseCase,
            InventoryRepository inventoryRepository
    ) {
        this.adjustStockUseCase = Objects.requireNonNull(adjustStockUseCase, "adjustStockUseCase");
        this.createInventoryUseCase = Objects.requireNonNull(createInventoryUseCase, "createInventoryUseCase");
        this.inventoryRepository = Objects.requireNonNull(inventoryRepository, "inventoryRepository");
    }

    @Override
    public AdjustInventoryItemsBatchResult execute(AdjustInventoryItemsBatchCommand command) {
        Id merchantId = command.merchantId();
        Id actorId = command.actorId();
        String scopeKey = command.scopeKey();
        String scopeId = command.scopeId();
        List<AdjustInventoryItemsBatchCommand.Line> lines = command.lines();
        List<String> adjustedIds = new ArrayList<>();
        if (lines != null) {
            for (AdjustInventoryItemsBatchCommand.Line line : lines) {
                InventoryItemResult synced = syncLine(merchantId, actorId, scopeKey, scopeId, line);
                if (synced != null && synced.id() != null) {
                    adjustedIds.add(synced.id());
                }
            }
        }
        return new AdjustInventoryItemsBatchResult(List.copyOf(adjustedIds));
    }

    private InventoryItemResult syncLine(
            Id merchantId,
            Id actorId,
            String scopeKey,
            String scopeId,
            AdjustInventoryItemsBatchCommand.Line line
    ) {
        Id targetItemId = line.inventoryItemId();
        if (targetItemId == null && line.sku() != null && !line.sku().isBlank() && line.locationId() != null) {
            Optional<InventoryItem> existing = inventoryRepository.findBySkuAndLocation(
                    line.sku().trim(),
                    line.locationId()
            );
            if (existing.isEmpty()) {
                CreateInventoryCommand createCommand = new CreateInventoryCommand(
                        line.sku().trim(),
                        line.variantId(),
                        merchantId,
                        line.locationId(),
                        line.newOnHandQuantity(),
                        0,
                        0,
                        0,
                        null,
                        actorId,
                        scopeKey,
                        scopeId
                );
                return createInventoryUseCase.execute(createCommand);
            }
            targetItemId = existing.get().getId();
        }
        AdjustStockCommand singleCommand = new AdjustStockCommand(
                targetItemId,
                line.newOnHandQuantity(),
                line.reason(),
                actorId,
                scopeKey,
                scopeId
        );
        return adjustStockUseCase.execute(singleCommand);
    }
}
