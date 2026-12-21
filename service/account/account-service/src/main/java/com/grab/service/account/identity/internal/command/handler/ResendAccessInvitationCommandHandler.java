package com.grab.service.account.identity.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.account.identity.internal.config.IdentityTransactional;
import com.identity.application.model.write.AccessInvitationResult;
import com.identity.application.model.write.ResendAccessInvitationCommand;
import com.identity.application.port.inbound.ResendAccessInvitationUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ResendAccessInvitationCommandHandler
        implements CommandHandler<ResendAccessInvitationCommand, AccessInvitationResult> {

    private final ResendAccessInvitationUseCase resendAccessInvitationUseCase;

    @Override
    @IdentityTransactional
    public AccessInvitationResult handle(ResendAccessInvitationCommand command) {
        return resendAccessInvitationUseCase.execute(command);
    }

    @Override
    public Class<ResendAccessInvitationCommand> getCommandType() {
        return ResendAccessInvitationCommand.class;
    }
}
