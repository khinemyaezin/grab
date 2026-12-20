package com.inventory.application.service;

import com.grab.framework.id.Id;
import com.inventory.application.model.write.CreateInventoryCommand;
import com.inventory.application.model.write.CreateInventoryItemsBatchCommand;
import com.inventory.application.model.write.CreateInventoryItemsBatchResult;
import com.inventory.application.model.write.InventoryItemResult;
import com.inventory.application.port.inbound.CreateInventoryItemsBatchUseCase;
import com.inventory.application.port.inbound.CreateInventoryUseCase;
import com.inventory.application.security.InventoryScopeManifest;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class CreateInventoryItemsBatchService implements CreateInventoryItemsBatchUseCase {

    private final CreateInventoryUseCase createInventoryUseCase;

    public CreateInventoryItemsBatchService(CreateInventoryUseCase createInventoryUseCase) {
        this.createInventoryUseCase = Objects.requireNonNull(createInventoryUseCase, "createInventoryUseCase");
    }

    @Override
    public CreateInventoryItemsBatchResult execute(CreateInventoryItemsBatchCommand command) {
        Id merchantId = command.merchantId();
        Id actorId = command.actorId();
        String scopeId = merchantId.getValue();
        String scopeKey = InventoryScopeManifest.FULFILLMENT_LOCATION_SCOPE_KEY;
        List<CreateInventoryItemsBatchCommand.Line> lines = command.lines();
        List<String> createdIds = new ArrayList<>();
        if (lines != null) {
            for (CreateInventoryItemsBatchCommand.Line line : lines) {
                CreateInventoryCommand singleCommand = new CreateInventoryCommand(
                        line.sku(),
                        line.variantId(),
                        merchantId,
                        line.locationId(),
                        line.initialQuantity(),
                        line.safetyStock(),
                        line.reorderPoint(),
                        line.reorderQuantity(),
                        line.maxStock(),
                        actorId,
                        scopeKey,
                        scopeId
                );
                InventoryItemResult created = createInventoryUseCase.execute(singleCommand);
                String itemId = created.id();
                createdIds.add(itemId);
            }
        }
        List<String> immutableIds = List.copyOf(createdIds);
        return new CreateInventoryItemsBatchResult(immutableIds);
    }
}
