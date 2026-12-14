package com.grab.service.sellerbff.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.sellerbff.internal.command.model.SellerIdentityAdminCommands.ChangeAssignmentStatusCommand;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.AccessAssignmentOutboundResult;
import org.springframework.stereotype.Component;

@Component
public class ChangeAssignmentStatusCommandHandler implements CommandHandler<ChangeAssignmentStatusCommand, AccessAssignmentOutboundResult> {

    private final SellerIdentityAdminOutboundPort outboundPort;

    public ChangeAssignmentStatusCommandHandler(SellerIdentityAdminOutboundPort outboundPort) {
        this.outboundPort = outboundPort;
    }

    @Override
    public AccessAssignmentOutboundResult handle(ChangeAssignmentStatusCommand command) {
        return outboundPort.changeAssignmentStatus(
                command.assignmentId(),
                command.status(),
                command.actorUserId(),
                command.actorScopeKey(),
                command.actorScopeId(),
                command.actorRoles()
        );
    }

    @Override
    public Class<ChangeAssignmentStatusCommand> getCommandType() {
        return ChangeAssignmentStatusCommand.class;
    }
}
