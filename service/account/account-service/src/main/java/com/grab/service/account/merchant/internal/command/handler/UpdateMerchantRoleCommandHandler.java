package com.grab.service.account.merchant.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.account.merchant.internal.config.MerchantTransactional;
import com.merchant.application.model.write.MerchantRoleResult;
import com.merchant.application.model.write.UpdateMerchantRoleCommand;
import com.merchant.application.port.inbound.UpdateMerchantRoleUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UpdateMerchantRoleCommandHandler implements CommandHandler<UpdateMerchantRoleCommand, MerchantRoleResult> {

    private final UpdateMerchantRoleUseCase useCase;

    @Override
    @MerchantTransactional
    public MerchantRoleResult handle(UpdateMerchantRoleCommand command) {
        return useCase.execute(command);
    }

    @Override
    public Class<UpdateMerchantRoleCommand> getCommandType() {
        return UpdateMerchantRoleCommand.class;
    }
}
