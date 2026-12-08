package com.grab.service.sellerbff.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.sellerbff.internal.command.model.SellerProductCommands.CreateProductMediaUploadCommand;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.CreateProductMediaUploadRecord;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductMediaUploadOutboundResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CreateProductMediaUploadCommandHandler
        implements CommandHandler<CreateProductMediaUploadCommand, ProductMediaUploadOutboundResult> {

    private final SellerProductCatalogOutboundPort catalogOutboundPort;

    @Override
    public ProductMediaUploadOutboundResult handle(CreateProductMediaUploadCommand command) {
        CreateProductMediaUploadRecord record = new CreateProductMediaUploadRecord(
                command.merchantId(),
                command.productId(),
                command.filename(),
                command.contentType(),
                command.sizeBytes()
        );
        return catalogOutboundPort.createProductMediaUpload(record);
    }

    @Override
    public Class<CreateProductMediaUploadCommand> getCommandType() {
        return CreateProductMediaUploadCommand.class;
    }
}
