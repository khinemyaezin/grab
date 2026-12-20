package com.grab.service.sellerbff.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.RemoveRoleCommand;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RemoveSellerRoleCommandHandler implements CommandHandler<RemoveRoleCommand, Void> {

    private final SellerMerchantOutboundPort outboundPort;

    @Override
    public Void handle(RemoveRoleCommand command) {
        outboundPort.removeRole(command.merchantId(), command.roleCode(), command.scopeKey(), command.scopeId());
        return null;
    }

    @Override
    public Class<RemoveRoleCommand> getCommandType() {
        return RemoveRoleCommand.class;
    }
}
