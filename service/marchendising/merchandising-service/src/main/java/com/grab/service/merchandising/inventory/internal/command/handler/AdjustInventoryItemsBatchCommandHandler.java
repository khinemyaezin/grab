package com.grab.service.merchandising.inventory.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.merchandising.inventory.internal.config.InventoryTransactional;
import com.inventory.application.model.write.AdjustInventoryItemsBatchCommand;
import com.inventory.application.model.write.AdjustInventoryItemsBatchResult;
import com.inventory.application.port.inbound.AdjustInventoryItemsBatchUseCase;
import org.springframework.stereotype.Component;

@Component
public class AdjustInventoryItemsBatchCommandHandler
        implements CommandHandler<AdjustInventoryItemsBatchCommand, AdjustInventoryItemsBatchResult> {

    private final AdjustInventoryItemsBatchUseCase adjustInventoryItemsBatchUseCase;

    public AdjustInventoryItemsBatchCommandHandler(
            AdjustInventoryItemsBatchUseCase adjustInventoryItemsBatchUseCase
    ) {
        this.adjustInventoryItemsBatchUseCase = adjustInventoryItemsBatchUseCase;
    }

    @Override
    @InventoryTransactional
    public AdjustInventoryItemsBatchResult handle(AdjustInventoryItemsBatchCommand command) {
        return adjustInventoryItemsBatchUseCase.execute(command);
    }

    @Override
    public Class<AdjustInventoryItemsBatchCommand> getCommandType() {
        return AdjustInventoryItemsBatchCommand.class;
    }
}
