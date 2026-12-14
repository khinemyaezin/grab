package com.grab.service.sellerbff.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.sellerbff.internal.command.model.SellerIdentityAdminCommands.SwitchAccessContextCommand;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.SellerAuthOutboundResult;
import org.springframework.stereotype.Component;

@Component
public class SwitchSellerAccessContextCommandHandler implements CommandHandler<SwitchAccessContextCommand, SellerAuthOutboundResult> {

    private final SellerIdentityAdminOutboundPort outboundPort;

    public SwitchSellerAccessContextCommandHandler(SellerIdentityAdminOutboundPort outboundPort) {
        this.outboundPort = outboundPort;
    }

    @Override
    public SellerAuthOutboundResult handle(SwitchAccessContextCommand command) {
        return outboundPort.switchAccessContext(
                command.userId(),
                command.targetAssignmentId(),
                command.currentRefreshToken()
        );
    }

    @Override
    public Class<SwitchAccessContextCommand> getCommandType() {
        return SwitchAccessContextCommand.class;
    }
}
