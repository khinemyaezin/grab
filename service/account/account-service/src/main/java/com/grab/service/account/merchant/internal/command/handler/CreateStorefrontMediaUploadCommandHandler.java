package com.grab.service.account.merchant.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.account.merchant.internal.config.MerchantTransactional;
import com.merchant.application.model.write.CreateStorefrontMediaUploadCommand;
import com.merchant.application.model.write.StorefrontMediaUploadResult;
import com.merchant.application.port.inbound.CreateStorefrontMediaUploadUseCase;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;

@Component
public class CreateStorefrontMediaUploadCommandHandler
        implements CommandHandler<CreateStorefrontMediaUploadCommand, StorefrontMediaUploadResult> {

    private final CreateStorefrontMediaUploadUseCase useCase;

    public CreateStorefrontMediaUploadCommandHandler(CreateStorefrontMediaUploadUseCase useCase) {
        this.useCase = useCase;
    }

    @Override
    @MerchantTransactional(propagation = Propagation.NOT_SUPPORTED)
    public StorefrontMediaUploadResult handle(CreateStorefrontMediaUploadCommand command) {
        return useCase.execute(command);
    }

    @Override
    public Class<CreateStorefrontMediaUploadCommand> getCommandType() {
        return CreateStorefrontMediaUploadCommand.class;
    }
}
