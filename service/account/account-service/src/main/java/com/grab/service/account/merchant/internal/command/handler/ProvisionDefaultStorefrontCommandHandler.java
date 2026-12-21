package com.grab.service.account.merchant.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.account.merchant.internal.config.MerchantTransactional;
import com.merchant.application.model.write.ProvisionDefaultStorefrontCommand;
import com.merchant.application.model.write.ProvisionDefaultStorefrontResult;
import com.merchant.application.port.inbound.ProvisionDefaultStorefrontUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;

@Component
@RequiredArgsConstructor
public class ProvisionDefaultStorefrontCommandHandler
        implements CommandHandler<ProvisionDefaultStorefrontCommand, ProvisionDefaultStorefrontResult> {

    private final ProvisionDefaultStorefrontUseCase useCase;

    @Override
    @MerchantTransactional(propagation = Propagation.REQUIRES_NEW)
    public ProvisionDefaultStorefrontResult handle(ProvisionDefaultStorefrontCommand command) {
        return useCase.execute(command);
    }

    @Override
    public Class<ProvisionDefaultStorefrontCommand> getCommandType() {
        return ProvisionDefaultStorefrontCommand.class;
    }
}
