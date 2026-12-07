package com.grab.service.merchandising.pricing.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.merchandising.pricing.internal.config.PricingTransactional;
import com.pricing.application.model.write.DeletePriceSetsBatchCommand;
import com.pricing.application.port.inbound.DeletePriceSetsBatchUseCase;
import org.springframework.stereotype.Component;

@Component
public class DeletePriceSetsBatchCommandHandler
        implements CommandHandler<DeletePriceSetsBatchCommand, Void> {

    private final DeletePriceSetsBatchUseCase deletePriceSetsBatchUseCase;

    public DeletePriceSetsBatchCommandHandler(DeletePriceSetsBatchUseCase deletePriceSetsBatchUseCase) {
        this.deletePriceSetsBatchUseCase = deletePriceSetsBatchUseCase;
    }

    @Override
    @PricingTransactional
    public Void handle(DeletePriceSetsBatchCommand command) {
        deletePriceSetsBatchUseCase.execute(command);
        return null;
    }

    @Override
    public Class<DeletePriceSetsBatchCommand> getCommandType() {
        return DeletePriceSetsBatchCommand.class;
    }
}
