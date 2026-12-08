package com.grab.service.sellerbff.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.sellerbff.internal.command.model.SellerProductCommands.DeleteSellerVariantCommand;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DeleteSellerVariantCommandHandler implements CommandHandler<DeleteSellerVariantCommand, Void> {

    private final SellerProductCatalogOutboundPort catalogOutboundPort;

    @Override
    public Void handle(DeleteSellerVariantCommand command) {
        catalogOutboundPort.deleteVariant(command.merchantId(), command.productId(), command.variantId());
        return null;
    }

    @Override
    public Class<DeleteSellerVariantCommand> getCommandType() {
        return DeleteSellerVariantCommand.class;
    }
}
