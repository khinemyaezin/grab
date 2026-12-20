package com.grab.service.account.identity.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.account.identity.internal.config.IdentityTransactional;
import com.identity.application.model.write.RoleResult;
import com.identity.application.model.write.UpdateRoleCommand;
import com.identity.application.port.inbound.UpdateRoleUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UpdateRoleCommandHandler implements CommandHandler<UpdateRoleCommand, RoleResult> {

    private final UpdateRoleUseCase updateRoleUseCase;

    @Override
    @IdentityTransactional
    public RoleResult handle(UpdateRoleCommand command) {
        return updateRoleUseCase.execute(command);
    }

    @Override
    public Class<UpdateRoleCommand> getCommandType() {
        return UpdateRoleCommand.class;
    }
}
