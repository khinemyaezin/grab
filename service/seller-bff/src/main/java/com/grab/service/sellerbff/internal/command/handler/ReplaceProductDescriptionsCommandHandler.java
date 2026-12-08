package com.grab.service.sellerbff.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.sellerbff.internal.command.model.SellerProductCommands.ReplaceProductDescriptionsCommand;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductDescriptionsOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ReplaceProductDescriptionsRecord;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ReplaceProductDescriptionsCommandHandler
        implements CommandHandler<ReplaceProductDescriptionsCommand, ProductDescriptionsOutboundResult> {

    private final SellerProductCatalogOutboundPort catalogOutboundPort;

    @Override
    public ProductDescriptionsOutboundResult handle(ReplaceProductDescriptionsCommand command) {
        ReplaceProductDescriptionsRecord record = new ReplaceProductDescriptionsRecord(
                command.merchantId(),
                command.productId(),
                command.descriptions()
        );
        return catalogOutboundPort.replaceProductDescriptions(record);
    }

    @Override
    public Class<ReplaceProductDescriptionsCommand> getCommandType() {
        return ReplaceProductDescriptionsCommand.class;
    }
}
