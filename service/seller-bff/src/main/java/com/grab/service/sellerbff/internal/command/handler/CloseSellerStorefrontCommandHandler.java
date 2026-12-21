package com.grab.service.sellerbff.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.CloseSellerStorefrontCommand;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.StorefrontOutboundResult;
import org.springframework.stereotype.Component;

@Component
public class CloseSellerStorefrontCommandHandler
        implements CommandHandler<CloseSellerStorefrontCommand, StorefrontOutboundResult> {

    private final SellerMerchantOutboundPort outboundPort;

    public CloseSellerStorefrontCommandHandler(SellerMerchantOutboundPort outboundPort) {
        this.outboundPort = outboundPort;
    }

    @Override
    public StorefrontOutboundResult handle(CloseSellerStorefrontCommand command) {
        return outboundPort.closeStorefront(command.merchantId(), command.storefrontId(), command.reason());
    }

    @Override
    public Class<CloseSellerStorefrontCommand> getCommandType() {
        return CloseSellerStorefrontCommand.class;
    }
}
