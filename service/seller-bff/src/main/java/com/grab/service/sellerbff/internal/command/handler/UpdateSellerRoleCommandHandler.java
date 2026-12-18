package com.grab.service.sellerbff.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.UpdateRoleCommand;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.RoleOutboundResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UpdateSellerRoleCommandHandler implements CommandHandler<UpdateRoleCommand, RoleOutboundResult> {

    private final SellerMerchantOutboundPort outboundPort;

    @Override
    public RoleOutboundResult handle(UpdateRoleCommand command) {
        return outboundPort.updateRole(command.merchantId(), command.roleCode(), command.request());
    }

    @Override
    public Class<UpdateRoleCommand> getCommandType() {
        return UpdateRoleCommand.class;
    }
}
