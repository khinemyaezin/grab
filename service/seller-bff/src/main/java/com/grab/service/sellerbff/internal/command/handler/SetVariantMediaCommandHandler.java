package com.grab.service.sellerbff.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.sellerbff.internal.command.model.SellerProductCommands.SetVariantMediaCommand;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.SetVariantMediaOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.SetVariantMediaRecord;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SetVariantMediaCommandHandler
        implements CommandHandler<SetVariantMediaCommand, SetVariantMediaOutboundResult> {

    private final SellerProductCatalogOutboundPort catalogOutboundPort;

    @Override
    public SetVariantMediaOutboundResult handle(SetVariantMediaCommand command) {
        SetVariantMediaRecord record = new SetVariantMediaRecord(
                command.merchantId(),
                command.productId(),
                command.variantId(),
                command.mediaIds(),
                command.thumbnailMediaId()
        );
        return catalogOutboundPort.setVariantMedia(record);
    }

    @Override
    public Class<SetVariantMediaCommand> getCommandType() {
        return SetVariantMediaCommand.class;
    }
}
