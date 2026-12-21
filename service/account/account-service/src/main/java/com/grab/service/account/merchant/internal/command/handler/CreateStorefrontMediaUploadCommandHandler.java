package com.grab.service.account.merchant.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.account.merchant.internal.config.MerchantReadTransactional;
import com.merchant.application.model.write.CreateStorefrontMediaUploadCommand;
import com.merchant.application.model.write.StorefrontMediaUploadResult;
import com.merchant.application.port.inbound.CreateStorefrontMediaUploadUseCase;
import org.springframework.stereotype.Component;

@Component
public class CreateStorefrontMediaUploadCommandHandler
        implements CommandHandler<CreateStorefrontMediaUploadCommand, StorefrontMediaUploadResult> {

    private final CreateStorefrontMediaUploadUseCase useCase;

    public CreateStorefrontMediaUploadCommandHandler(CreateStorefrontMediaUploadUseCase useCase) {
        this.useCase = useCase;
    }

    @Override
    @MerchantReadTransactional
    public StorefrontMediaUploadResult handle(CreateStorefrontMediaUploadCommand command) {
        return useCase.execute(command);
    }

    @Override
    public Class<CreateStorefrontMediaUploadCommand> getCommandType() {
        return CreateStorefrontMediaUploadCommand.class;
    }
}
