package com.grab.service.merchandising.pricing.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.merchandising.pricing.internal.config.PricingTransactional;
import com.pricing.application.model.write.UpsertVariantPricesBatchCommand;
import com.pricing.application.model.write.UpsertVariantPricesBatchResult;
import com.pricing.application.port.inbound.UpsertVariantPricesBatchUseCase;
import org.springframework.stereotype.Component;

@Component
public class UpsertVariantPricesBatchCommandHandler
        implements CommandHandler<UpsertVariantPricesBatchCommand, UpsertVariantPricesBatchResult> {

    private final UpsertVariantPricesBatchUseCase upsertVariantPricesBatchUseCase;

    public UpsertVariantPricesBatchCommandHandler(
            UpsertVariantPricesBatchUseCase upsertVariantPricesBatchUseCase
    ) {
        this.upsertVariantPricesBatchUseCase = upsertVariantPricesBatchUseCase;
    }

    @Override
    @PricingTransactional
    public UpsertVariantPricesBatchResult handle(UpsertVariantPricesBatchCommand command) {
        return upsertVariantPricesBatchUseCase.execute(command);
    }

    @Override
    public Class<UpsertVariantPricesBatchCommand> getCommandType() {
        return UpsertVariantPricesBatchCommand.class;
    }
}
