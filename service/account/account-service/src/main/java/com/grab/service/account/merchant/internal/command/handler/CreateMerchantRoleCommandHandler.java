package com.grab.service.account.merchant.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.account.merchant.internal.config.MerchantTransactional;
import com.merchant.application.model.write.CreateMerchantRoleCommand;
import com.merchant.application.model.write.MerchantRoleResult;
import com.merchant.application.port.inbound.CreateMerchantRoleUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CreateMerchantRoleCommandHandler implements CommandHandler<CreateMerchantRoleCommand, MerchantRoleResult> {

    private final CreateMerchantRoleUseCase useCase;

    @Override
    @MerchantTransactional
    public MerchantRoleResult handle(CreateMerchantRoleCommand command) {
        return useCase.execute(command);
    }

    @Override
    public Class<CreateMerchantRoleCommand> getCommandType() {
        return CreateMerchantRoleCommand.class;
    }
}
