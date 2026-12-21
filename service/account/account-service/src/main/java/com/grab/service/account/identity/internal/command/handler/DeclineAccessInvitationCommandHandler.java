package com.grab.service.account.identity.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.account.identity.internal.config.IdentityTransactional;
import com.identity.application.model.write.AccessInvitationResult;
import com.identity.application.model.write.DeclineAccessInvitationCommand;
import com.identity.application.port.inbound.DeclineAccessInvitationUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DeclineAccessInvitationCommandHandler
        implements CommandHandler<DeclineAccessInvitationCommand, AccessInvitationResult> {

    private final DeclineAccessInvitationUseCase declineAccessInvitationUseCase;

    @Override
    @IdentityTransactional
    public AccessInvitationResult handle(DeclineAccessInvitationCommand command) {
        return declineAccessInvitationUseCase.execute(command);
    }

    @Override
    public Class<DeclineAccessInvitationCommand> getCommandType() {
        return DeclineAccessInvitationCommand.class;
    }
}
