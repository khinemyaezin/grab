package com.grab.service.sellerbff.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.ActivateSellerStorefrontCommand;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.StorefrontOutboundResult;
import org.springframework.stereotype.Component;

@Component
public class ActivateSellerStorefrontCommandHandler
        implements CommandHandler<ActivateSellerStorefrontCommand, StorefrontOutboundResult> {

    private final SellerMerchantOutboundPort outboundPort;

    public ActivateSellerStorefrontCommandHandler(SellerMerchantOutboundPort outboundPort) {
        this.outboundPort = outboundPort;
    }

    @Override
    public StorefrontOutboundResult handle(ActivateSellerStorefrontCommand command) {
        return outboundPort.activateStorefront(command.merchantId(), command.storefrontId());
    }

    @Override
    public Class<ActivateSellerStorefrontCommand> getCommandType() {
        return ActivateSellerStorefrontCommand.class;
    }
}
