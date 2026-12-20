package com.grab.service.merchandising.pricing.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.merchandising.pricing.internal.config.PricingTransactional;
import com.pricing.application.model.write.CreateVariantPriceSetsBatchCommand;
import com.pricing.application.model.write.CreateVariantPriceSetsBatchResult;
import com.pricing.application.port.inbound.CreateVariantPriceSetsBatchUseCase;
import org.springframework.stereotype.Component;

@Component
public class CreateVariantPriceSetsBatchCommandHandler
        implements CommandHandler<CreateVariantPriceSetsBatchCommand, CreateVariantPriceSetsBatchResult> {

    private final CreateVariantPriceSetsBatchUseCase createVariantPriceSetsBatchUseCase;

    public CreateVariantPriceSetsBatchCommandHandler(
            CreateVariantPriceSetsBatchUseCase createVariantPriceSetsBatchUseCase
    ) {
        this.createVariantPriceSetsBatchUseCase = createVariantPriceSetsBatchUseCase;
    }

    @Override
    @PricingTransactional
    public CreateVariantPriceSetsBatchResult handle(CreateVariantPriceSetsBatchCommand command) {
        return createVariantPriceSetsBatchUseCase.execute(command);
    }

    @Override
    public Class<CreateVariantPriceSetsBatchCommand> getCommandType() {
        return CreateVariantPriceSetsBatchCommand.class;
    }
}
