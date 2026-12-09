package com.grab.service.merchandising.catalog.internal.command.handler;

import com.catalog.application.model.write.RestoreVariantCommand;
import com.catalog.application.port.inbound.RestoreVariantUseCase;
import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.merchandising.catalog.internal.config.CatalogTransactional;
import org.springframework.stereotype.Component;

@Component
public class RestoreVariantCommandHandler implements CommandHandler<RestoreVariantCommand, Void> {

    private final RestoreVariantUseCase restoreVariantUseCase;

    public RestoreVariantCommandHandler(RestoreVariantUseCase restoreVariantUseCase) {
        this.restoreVariantUseCase = restoreVariantUseCase;
    }

    @Override
    @CatalogTransactional
    public Void handle(RestoreVariantCommand command) {
        restoreVariantUseCase.execute(command);
        return null;
    }

    @Override
    public Class<RestoreVariantCommand> getCommandType() {
        return RestoreVariantCommand.class;
    }
}
