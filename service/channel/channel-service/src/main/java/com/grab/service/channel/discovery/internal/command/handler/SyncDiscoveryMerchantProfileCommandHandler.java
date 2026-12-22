package com.grab.service.channel.discovery.internal.command.handler;

import com.grab.discovery.application.model.write.SyncDiscoveryMerchantProfileCommand;
import com.grab.discovery.application.port.inbound.SyncDiscoveryMerchantProfileUseCase;
import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.channel.discovery.internal.config.DiscoveryTransactional;
import org.springframework.stereotype.Component;

@Component
public class SyncDiscoveryMerchantProfileCommandHandler
        implements CommandHandler<SyncDiscoveryMerchantProfileCommand, Void> {

    private final SyncDiscoveryMerchantProfileUseCase useCase;

    public SyncDiscoveryMerchantProfileCommandHandler(SyncDiscoveryMerchantProfileUseCase useCase) {
        this.useCase = useCase;
    }

    @Override
    @DiscoveryTransactional
    public Void handle(SyncDiscoveryMerchantProfileCommand command) {
        useCase.execute(command);
        return null;
    }

    @Override
    public Class<SyncDiscoveryMerchantProfileCommand> getCommandType() {
        return SyncDiscoveryMerchantProfileCommand.class;
    }
}
