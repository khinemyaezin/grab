package com.grab.service.sellerbff.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.sellerbff.internal.command.model.SellerIdentityAdminCommands.GrantAccessCommand;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.AccessAssignmentOutboundResult;
import org.springframework.stereotype.Component;

@Component
public class GrantSellerAccessCommandHandler implements CommandHandler<GrantAccessCommand, AccessAssignmentOutboundResult> {

    private final SellerIdentityAdminOutboundPort outboundPort;

    public GrantSellerAccessCommandHandler(SellerIdentityAdminOutboundPort outboundPort) {
        this.outboundPort = outboundPort;
    }

    @Override
    public AccessAssignmentOutboundResult handle(GrantAccessCommand command) {
        return outboundPort.grantAccess(
                command.request(),
                command.actorUserId(),
                command.actorScopeKey(),
                command.actorScopeId(),
                command.actorRoles()
        );
    }

    @Override
    public Class<GrantAccessCommand> getCommandType() {
        return GrantAccessCommand.class;
    }
}
