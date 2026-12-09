package com.grab.service.merchandising.pricing.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.merchandising.pricing.internal.config.PricingTransactional;
import com.pricing.application.model.write.RevertVariantPricesBatchCommand;
import com.pricing.application.port.inbound.RevertVariantPricesBatchUseCase;
import org.springframework.stereotype.Component;

@Component
public class RevertVariantPricesBatchCommandHandler
        implements CommandHandler<RevertVariantPricesBatchCommand, Void> {

    private final RevertVariantPricesBatchUseCase revertVariantPricesBatchUseCase;

    public RevertVariantPricesBatchCommandHandler(
            RevertVariantPricesBatchUseCase revertVariantPricesBatchUseCase
    ) {
        this.revertVariantPricesBatchUseCase = revertVariantPricesBatchUseCase;
    }

    @Override
    @PricingTransactional
    public Void handle(RevertVariantPricesBatchCommand command) {
        revertVariantPricesBatchUseCase.execute(command);
        return null;
    }

    @Override
    public Class<RevertVariantPricesBatchCommand> getCommandType() {
        return RevertVariantPricesBatchCommand.class;
    }
}
