package com.grab.service.merchandising.catalog.internal.command.handler;

import com.catalog.application.model.write.PublishProductTargetsCommand;
import com.catalog.application.model.write.PublishProductTargetsResult;
import com.catalog.application.port.inbound.PublishProductTargetsUseCase;
import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.merchandising.catalog.internal.config.CatalogTransactional;
import org.springframework.stereotype.Component;

@Component
public class PublishProductTargetsCommandHandler
        implements CommandHandler<PublishProductTargetsCommand, PublishProductTargetsResult> {

    private final PublishProductTargetsUseCase publishProductTargetsUseCase;

    public PublishProductTargetsCommandHandler(PublishProductTargetsUseCase publishProductTargetsUseCase) {
        this.publishProductTargetsUseCase = publishProductTargetsUseCase;
    }

    @Override
    @CatalogTransactional
    public PublishProductTargetsResult handle(PublishProductTargetsCommand command) {
        return publishProductTargetsUseCase.execute(command);
    }

    @Override
    public Class<PublishProductTargetsCommand> getCommandType() {
        return PublishProductTargetsCommand.class;
    }
}
