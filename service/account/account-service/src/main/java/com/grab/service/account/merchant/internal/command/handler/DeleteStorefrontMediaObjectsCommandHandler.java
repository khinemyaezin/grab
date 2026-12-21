package com.grab.service.account.merchant.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.account.merchant.internal.config.MerchantTransactional;
import com.merchant.application.model.write.DeleteStorefrontMediaObjectsCommand;
import com.merchant.application.port.inbound.DeleteStorefrontMediaObjectsUseCase;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;

@Component
public class DeleteStorefrontMediaObjectsCommandHandler
        implements CommandHandler<DeleteStorefrontMediaObjectsCommand, Void> {

    private final DeleteStorefrontMediaObjectsUseCase useCase;

    public DeleteStorefrontMediaObjectsCommandHandler(DeleteStorefrontMediaObjectsUseCase useCase) {
        this.useCase = useCase;
    }

    @Override
    @MerchantTransactional(propagation = Propagation.NOT_SUPPORTED)
    public Void handle(DeleteStorefrontMediaObjectsCommand command) {
        useCase.execute(command);
        return null;
    }

    @Override
    public Class<DeleteStorefrontMediaObjectsCommand> getCommandType() {
        return DeleteStorefrontMediaObjectsCommand.class;
    }
}
