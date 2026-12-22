package com.grab.service.merchandising.inventory.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.merchandising.inventory.internal.config.InventoryTransactional;
import com.inventory.application.model.write.EnsureHomeDispatchChannelRouteCommand;
import com.inventory.application.model.write.HomeDispatchResult;
import com.inventory.application.port.inbound.EnsureHomeDispatchChannelRouteUseCase;
import org.springframework.stereotype.Component;

@Component
public class EnsureHomeDispatchChannelRouteCommandHandler
        implements CommandHandler<EnsureHomeDispatchChannelRouteCommand, HomeDispatchResult> {

    private final EnsureHomeDispatchChannelRouteUseCase useCase;

    public EnsureHomeDispatchChannelRouteCommandHandler(EnsureHomeDispatchChannelRouteUseCase useCase) {
        this.useCase = useCase;
    }

    @Override
    @InventoryTransactional
    public HomeDispatchResult handle(EnsureHomeDispatchChannelRouteCommand command) {
        return useCase.execute(command);
    }

    @Override
    public Class<EnsureHomeDispatchChannelRouteCommand> getCommandType() {
        return EnsureHomeDispatchChannelRouteCommand.class;
    }
}
