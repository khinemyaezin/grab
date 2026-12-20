package com.inventory.application.port.inbound;

import com.inventory.application.model.write.CreateInventoryItemsBatchCommand;
import com.inventory.application.model.write.CreateInventoryItemsBatchResult;

public interface CreateInventoryItemsBatchUseCase {

    CreateInventoryItemsBatchResult execute(CreateInventoryItemsBatchCommand command);
}
