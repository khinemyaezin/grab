package com.grab.service.account.identity.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.account.identity.internal.config.IdentityTransactional;
import com.identity.application.model.write.RevokeSessionsByRoleCommand;
import com.identity.application.port.inbound.RevokeSessionsByRoleUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RevokeSessionsByRoleCommandHandler
        implements CommandHandler<RevokeSessionsByRoleCommand, Void> {

    private final RevokeSessionsByRoleUseCase revokeSessionsByRoleUseCase;

    @Override
    @IdentityTransactional
    public Void handle(RevokeSessionsByRoleCommand command) {
        revokeSessionsByRoleUseCase.execute(command);
        return null;
    }

    @Override
    public Class<RevokeSessionsByRoleCommand> getCommandType() {
        return RevokeSessionsByRoleCommand.class;
    }
}
