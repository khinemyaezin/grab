package com.inventory.application.port.inbound;

import com.inventory.application.model.write.DiscontinueInventoryItemsBatchCommand;

public interface DiscontinueInventoryItemsBatchUseCase {

    void execute(DiscontinueInventoryItemsBatchCommand command);
}
