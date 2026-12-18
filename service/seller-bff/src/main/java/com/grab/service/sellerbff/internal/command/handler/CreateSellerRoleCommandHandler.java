package com.grab.service.sellerbff.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.CreateRoleCommand;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.RoleOutboundResult;
import org.springframework.stereotype.Component;

@Component
public class CreateSellerRoleCommandHandler implements CommandHandler<CreateRoleCommand, RoleOutboundResult> {

    private final SellerMerchantOutboundPort outboundPort;

    public CreateSellerRoleCommandHandler(SellerMerchantOutboundPort outboundPort) {
        this.outboundPort = outboundPort;
    }

    @Override
    public RoleOutboundResult handle(CreateRoleCommand command) {
        return outboundPort.createRole(command.merchantId(), command.request());
    }

    @Override
    public Class<CreateRoleCommand> getCommandType() {
        return CreateRoleCommand.class;
    }
}
