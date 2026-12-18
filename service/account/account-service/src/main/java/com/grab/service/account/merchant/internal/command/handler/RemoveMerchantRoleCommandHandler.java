package com.grab.service.account.merchant.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.account.merchant.internal.config.MerchantTransactional;
import com.merchant.application.model.write.RemoveMerchantRoleCommand;
import com.merchant.application.port.inbound.RemoveMerchantRoleUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RemoveMerchantRoleCommandHandler implements CommandHandler<RemoveMerchantRoleCommand, Void> {

    private final RemoveMerchantRoleUseCase useCase;

    @Override
    @MerchantTransactional
    public Void handle(RemoveMerchantRoleCommand command) {
        useCase.execute(command);
        return null;
    }

    @Override
    public Class<RemoveMerchantRoleCommand> getCommandType() {
        return RemoveMerchantRoleCommand.class;
    }
}
