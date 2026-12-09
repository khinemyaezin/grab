package com.inventory.application.port.inbound;

import com.inventory.application.model.write.AdjustInventoryItemsBatchCommand;
import com.inventory.application.model.write.AdjustInventoryItemsBatchResult;

public interface AdjustInventoryItemsBatchUseCase {

    AdjustInventoryItemsBatchResult execute(AdjustInventoryItemsBatchCommand command);
}
