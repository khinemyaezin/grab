package com.grab.service.merchandising.inventory.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.merchandising.inventory.internal.config.InventoryTransactional;
import com.inventory.application.model.write.DiscontinueInventoryItemsBatchCommand;
import com.inventory.application.port.inbound.DiscontinueInventoryItemsBatchUseCase;
import org.springframework.stereotype.Component;

@Component
public class DiscontinueInventoryItemsBatchCommandHandler
        implements CommandHandler<DiscontinueInventoryItemsBatchCommand, Void> {

    private final DiscontinueInventoryItemsBatchUseCase discontinueInventoryItemsBatchUseCase;

    public DiscontinueInventoryItemsBatchCommandHandler(
            DiscontinueInventoryItemsBatchUseCase discontinueInventoryItemsBatchUseCase
    ) {
        this.discontinueInventoryItemsBatchUseCase = discontinueInventoryItemsBatchUseCase;
    }

    @Override
    @InventoryTransactional
    public Void handle(DiscontinueInventoryItemsBatchCommand command) {
        discontinueInventoryItemsBatchUseCase.execute(command);
        return null;
    }

    @Override
    public Class<DiscontinueInventoryItemsBatchCommand> getCommandType() {
        return DiscontinueInventoryItemsBatchCommand.class;
    }
}
