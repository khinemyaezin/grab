package com.inventory.application.service;

import com.grab.framework.id.Id;
import com.inventory.application.model.write.DiscontinueInventoryCommand;
import com.inventory.application.model.write.DiscontinueInventoryItemsBatchCommand;
import com.inventory.application.port.inbound.DiscontinueInventoryItemsBatchUseCase;
import com.inventory.application.port.inbound.DiscontinueInventoryUseCase;
import com.inventory.application.security.InventoryScopeManifest;

import java.util.List;
import java.util.Objects;

public class DiscontinueInventoryItemsBatchService implements DiscontinueInventoryItemsBatchUseCase {

    private final DiscontinueInventoryUseCase discontinueInventoryUseCase;

    public DiscontinueInventoryItemsBatchService(DiscontinueInventoryUseCase discontinueInventoryUseCase) {
        this.discontinueInventoryUseCase = Objects.requireNonNull(
                discontinueInventoryUseCase,
                "discontinueInventoryUseCase"
        );
    }

    @Override
    public void execute(DiscontinueInventoryItemsBatchCommand command) {
        Id merchantId = command.merchantId();
        Id actorId = command.actorId();
        String scopeId = merchantId.getValue();
        String scopeKey = InventoryScopeManifest.FULFILLMENT_LOCATION_SCOPE_KEY;
        List<Id> itemIds = command.inventoryItemIds();
        if (itemIds == null) {
            return;
        }
        for (Id itemId : itemIds) {
            DiscontinueInventoryCommand singleCommand = new DiscontinueInventoryCommand(
                    itemId,
                    actorId,
                    scopeKey,
                    scopeId
            );
            discontinueInventoryUseCase.execute(singleCommand);
        }
    }
}
