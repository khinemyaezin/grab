package com.grab.service.merchandising.catalog.internal.command.handler;

import com.catalog.application.model.write.RestoreProductSnapshotCommand;
import com.catalog.application.port.inbound.RestoreProductSnapshotUseCase;
import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.merchandising.catalog.internal.config.CatalogTransactional;
import org.springframework.stereotype.Component;

@Component
public class RestoreProductSnapshotCommandHandler implements CommandHandler<RestoreProductSnapshotCommand, Void> {

    private final RestoreProductSnapshotUseCase restoreProductSnapshotUseCase;

    public RestoreProductSnapshotCommandHandler(RestoreProductSnapshotUseCase restoreProductSnapshotUseCase) {
        this.restoreProductSnapshotUseCase = restoreProductSnapshotUseCase;
    }

    @Override
    @CatalogTransactional
    public Void handle(RestoreProductSnapshotCommand command) {
        restoreProductSnapshotUseCase.execute(command);
        return null;
    }

    @Override
    public Class<RestoreProductSnapshotCommand> getCommandType() {
        return RestoreProductSnapshotCommand.class;
    }
}
