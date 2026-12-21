package com.grab.service.sellerbff.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.SuspendSellerStorefrontCommand;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.StorefrontOutboundResult;
import org.springframework.stereotype.Component;

@Component
public class SuspendSellerStorefrontCommandHandler
        implements CommandHandler<SuspendSellerStorefrontCommand, StorefrontOutboundResult> {

    private final SellerMerchantOutboundPort outboundPort;

    public SuspendSellerStorefrontCommandHandler(SellerMerchantOutboundPort outboundPort) {
        this.outboundPort = outboundPort;
    }

    @Override
    public StorefrontOutboundResult handle(SuspendSellerStorefrontCommand command) {
        return outboundPort.suspendStorefront(command.merchantId(), command.storefrontId(), command.reason());
    }

    @Override
    public Class<SuspendSellerStorefrontCommand> getCommandType() {
        return SuspendSellerStorefrontCommand.class;
    }
}
