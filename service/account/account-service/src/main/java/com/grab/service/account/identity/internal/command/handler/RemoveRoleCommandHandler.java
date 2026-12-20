package com.grab.service.account.identity.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.account.identity.internal.config.IdentityTransactional;
import com.identity.application.model.write.RemoveRoleCommand;
import com.identity.application.port.inbound.RemoveRoleUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RemoveRoleCommandHandler implements CommandHandler<RemoveRoleCommand, Void> {

    private final RemoveRoleUseCase removeRoleUseCase;

    @Override
    @IdentityTransactional
    public Void handle(RemoveRoleCommand command) {
        removeRoleUseCase.execute(command);
        return null;
    }

    @Override
    public Class<RemoveRoleCommand> getCommandType() {
        return RemoveRoleCommand.class;
    }
}
