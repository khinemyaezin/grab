package com.grab.service.sellerbff.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.sellerbff.internal.command.model.SellerProductCommands.ModerateSellerProductCommand;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ModerateProductRecord;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductModerationOutboundResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ModerateSellerProductCommandHandler
        implements CommandHandler<ModerateSellerProductCommand, ProductModerationOutboundResult> {

    private final SellerProductCatalogOutboundPort catalogOutboundPort;

    @Override
    public ProductModerationOutboundResult handle(ModerateSellerProductCommand command) {
        ModerateProductRecord record = new ModerateProductRecord(
                command.merchantId(),
                command.productId(),
                command.action(),
                command.reason(),
                command.targetStatus()
        );
        return catalogOutboundPort.moderateProduct(record);
    }

    @Override
    public Class<ModerateSellerProductCommand> getCommandType() {
        return ModerateSellerProductCommand.class;
    }
}
