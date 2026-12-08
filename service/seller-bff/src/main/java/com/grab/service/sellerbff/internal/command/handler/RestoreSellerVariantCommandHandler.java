package com.grab.service.sellerbff.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.sellerbff.internal.command.model.SellerProductCommands.RestoreSellerVariantCommand;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RestoreSellerVariantCommandHandler implements CommandHandler<RestoreSellerVariantCommand, Void> {

    private final SellerProductCatalogOutboundPort catalogOutboundPort;

    @Override
    public Void handle(RestoreSellerVariantCommand command) {
        catalogOutboundPort.restoreVariant(command.merchantId(), command.productId(), command.variantId());
        return null;
    }

    @Override
    public Class<RestoreSellerVariantCommand> getCommandType() {
        return RestoreSellerVariantCommand.class;
    }
}
