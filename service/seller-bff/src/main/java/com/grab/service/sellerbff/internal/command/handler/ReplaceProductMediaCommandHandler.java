package com.grab.service.sellerbff.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.sellerbff.internal.command.model.SellerProductCommands.ReplaceProductMediaCommand;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductMediaOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ReplaceProductMediaRecord;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ReplaceProductMediaCommandHandler
        implements CommandHandler<ReplaceProductMediaCommand, ProductMediaOutboundResult> {

    private final SellerProductCatalogOutboundPort catalogOutboundPort;

    @Override
    public ProductMediaOutboundResult handle(ReplaceProductMediaCommand command) {
        ReplaceProductMediaRecord record = new ReplaceProductMediaRecord(
                command.merchantId(),
                command.productId(),
                command.medias()
        );
        return catalogOutboundPort.replaceProductMedia(record);
    }

    @Override
    public Class<ReplaceProductMediaCommand> getCommandType() {
        return ReplaceProductMediaCommand.class;
    }
}
