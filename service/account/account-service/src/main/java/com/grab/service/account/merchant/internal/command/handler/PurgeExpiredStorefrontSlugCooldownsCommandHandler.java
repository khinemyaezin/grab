package com.grab.service.account.merchant.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.account.merchant.internal.config.MerchantTransactional;
import com.merchant.application.model.write.PurgeExpiredStorefrontSlugCooldownsCommand;
import com.merchant.application.port.inbound.PurgeExpiredStorefrontSlugCooldownsUseCase;
import org.springframework.stereotype.Component;

@Component
public class PurgeExpiredStorefrontSlugCooldownsCommandHandler
        implements CommandHandler<PurgeExpiredStorefrontSlugCooldownsCommand, Integer> {

    private final PurgeExpiredStorefrontSlugCooldownsUseCase useCase;

    public PurgeExpiredStorefrontSlugCooldownsCommandHandler(PurgeExpiredStorefrontSlugCooldownsUseCase useCase) {
        this.useCase = useCase;
    }

    @Override
    @MerchantTransactional
    public Integer handle(PurgeExpiredStorefrontSlugCooldownsCommand command) {
        return useCase.execute(command);
    }

    @Override
    public Class<PurgeExpiredStorefrontSlugCooldownsCommand> getCommandType() {
        return PurgeExpiredStorefrontSlugCooldownsCommand.class;
    }
}
