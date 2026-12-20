package com.grab.service.merchandising.catalog.internal.command.handler;

import com.catalog.application.model.write.FinalizeRemovedVariantsCommand;
import com.catalog.application.port.inbound.FinalizeRemovedVariantsUseCase;
import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.merchandising.catalog.internal.config.CatalogTransactional;
import org.springframework.stereotype.Component;

@Component
public class FinalizeRemovedVariantsCommandHandler implements CommandHandler<FinalizeRemovedVariantsCommand, Void> {

    private final FinalizeRemovedVariantsUseCase finalizeRemovedVariantsUseCase;

    public FinalizeRemovedVariantsCommandHandler(FinalizeRemovedVariantsUseCase finalizeRemovedVariantsUseCase) {
        this.finalizeRemovedVariantsUseCase = finalizeRemovedVariantsUseCase;
    }

    @Override
    @CatalogTransactional
    public Void handle(FinalizeRemovedVariantsCommand command) {
        finalizeRemovedVariantsUseCase.execute(command);
        return null;
    }

    @Override
    public Class<FinalizeRemovedVariantsCommand> getCommandType() {
        return FinalizeRemovedVariantsCommand.class;
    }
}
