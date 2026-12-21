package com.grab.service.sellerbff.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.ReactivateSellerStorefrontCommand;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.StorefrontOutboundResult;
import org.springframework.stereotype.Component;

@Component
public class ReactivateSellerStorefrontCommandHandler
        implements CommandHandler<ReactivateSellerStorefrontCommand, StorefrontOutboundResult> {

    private final SellerMerchantOutboundPort outboundPort;

    public ReactivateSellerStorefrontCommandHandler(SellerMerchantOutboundPort outboundPort) {
        this.outboundPort = outboundPort;
    }

    @Override
    public StorefrontOutboundResult handle(ReactivateSellerStorefrontCommand command) {
        return outboundPort.reactivateStorefront(command.merchantId(), command.storefrontId());
    }

    @Override
    public Class<ReactivateSellerStorefrontCommand> getCommandType() {
        return ReactivateSellerStorefrontCommand.class;
    }
}
