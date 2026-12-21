package com.grab.service.account.merchant.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.account.merchant.internal.config.MerchantTransactional;
import com.merchant.adapter.persistence.exception.MerchantInfraException;
import com.merchant.application.model.write.LinkDefaultStorefrontChannelCommand;
import com.merchant.application.model.write.LinkDefaultStorefrontChannelResult;
import com.merchant.application.port.inbound.LinkDefaultStorefrontChannelUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;

@Component
@RequiredArgsConstructor
public class LinkDefaultStorefrontChannelCommandHandler
        implements CommandHandler<LinkDefaultStorefrontChannelCommand, LinkDefaultStorefrontChannelResult> {

    private final LinkDefaultStorefrontChannelUseCase useCase;

    @Override
    @Retryable(
            retryFor = MerchantInfraException.class,
            maxAttempts = 3,
            backoff = @Backoff(delay = 50, multiplier = 2, maxDelay = 200, random = true)
    )
    @MerchantTransactional(propagation = Propagation.REQUIRES_NEW)
    public LinkDefaultStorefrontChannelResult handle(LinkDefaultStorefrontChannelCommand command) {
        return useCase.execute(command);
    }

    @Override
    public Class<LinkDefaultStorefrontChannelCommand> getCommandType() {
        return LinkDefaultStorefrontChannelCommand.class;
    }
}
