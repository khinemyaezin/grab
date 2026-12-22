package com.grab.service.merchandising.inventory.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.merchandising.inventory.internal.config.InventoryTransactional;
import com.inventory.application.model.write.HomeDispatchResult;
import com.inventory.application.model.write.ProvisionHomeDispatchLocationCommand;
import com.inventory.application.port.inbound.ProvisionHomeDispatchLocationUseCase;
import org.springframework.stereotype.Component;

@Component
public class ProvisionHomeDispatchLocationCommandHandler
        implements CommandHandler<ProvisionHomeDispatchLocationCommand, HomeDispatchResult> {

    private final ProvisionHomeDispatchLocationUseCase useCase;

    public ProvisionHomeDispatchLocationCommandHandler(ProvisionHomeDispatchLocationUseCase useCase) {
        this.useCase = useCase;
    }

    @Override
    @InventoryTransactional
    public HomeDispatchResult handle(ProvisionHomeDispatchLocationCommand command) {
        return useCase.execute(command);
    }

    @Override
    public Class<ProvisionHomeDispatchLocationCommand> getCommandType() {
        return ProvisionHomeDispatchLocationCommand.class;
    }
}
