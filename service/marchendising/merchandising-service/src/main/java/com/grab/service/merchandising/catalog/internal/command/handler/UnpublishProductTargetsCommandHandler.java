package com.grab.service.merchandising.catalog.internal.command.handler;

import com.catalog.application.model.write.UnpublishProductTargetsCommand;
import com.catalog.application.model.write.UnpublishProductTargetsResult;
import com.catalog.application.port.inbound.UnpublishProductTargetsUseCase;
import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.merchandising.catalog.internal.config.CatalogTransactional;
import org.springframework.stereotype.Component;

@Component
public class UnpublishProductTargetsCommandHandler
        implements CommandHandler<UnpublishProductTargetsCommand, UnpublishProductTargetsResult> {

    private final UnpublishProductTargetsUseCase unpublishProductTargetsUseCase;

    public UnpublishProductTargetsCommandHandler(UnpublishProductTargetsUseCase unpublishProductTargetsUseCase) {
        this.unpublishProductTargetsUseCase = unpublishProductTargetsUseCase;
    }

    @Override
    @CatalogTransactional
    public UnpublishProductTargetsResult handle(UnpublishProductTargetsCommand command) {
        return unpublishProductTargetsUseCase.execute(command);
    }

    @Override
    public Class<UnpublishProductTargetsCommand> getCommandType() {
        return UnpublishProductTargetsCommand.class;
    }
}
