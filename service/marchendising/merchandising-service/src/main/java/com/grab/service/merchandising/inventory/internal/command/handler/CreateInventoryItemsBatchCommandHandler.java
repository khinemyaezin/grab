package com.grab.service.merchandising.inventory.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.merchandising.inventory.internal.config.InventoryTransactional;
import com.inventory.application.model.write.CreateInventoryItemsBatchCommand;
import com.inventory.application.model.write.CreateInventoryItemsBatchResult;
import com.inventory.application.port.inbound.CreateInventoryItemsBatchUseCase;
import org.springframework.stereotype.Component;

@Component
public class CreateInventoryItemsBatchCommandHandler
        implements CommandHandler<CreateInventoryItemsBatchCommand, CreateInventoryItemsBatchResult> {

    private final CreateInventoryItemsBatchUseCase createInventoryItemsBatchUseCase;

    public CreateInventoryItemsBatchCommandHandler(
            CreateInventoryItemsBatchUseCase createInventoryItemsBatchUseCase
    ) {
        this.createInventoryItemsBatchUseCase = createInventoryItemsBatchUseCase;
    }

    @Override
    @InventoryTransactional
    public CreateInventoryItemsBatchResult handle(CreateInventoryItemsBatchCommand command) {
        return createInventoryItemsBatchUseCase.execute(command);
    }

    @Override
    public Class<CreateInventoryItemsBatchCommand> getCommandType() {
        return CreateInventoryItemsBatchCommand.class;
    }
}
