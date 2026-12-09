package com.grab.service.sellerbff.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.sellerbff.internal.command.model.SellerProductCommands.CreateStagedMediaUploadCommand;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.CreateStagedMediaUploadRecord;
import com.grab.service.sellerbff.port.outbound.SellerProductCatalogOutboundPort.ProductMediaUploadOutboundResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CreateStagedMediaUploadCommandHandler
        implements CommandHandler<CreateStagedMediaUploadCommand, ProductMediaUploadOutboundResult> {

    private final SellerProductCatalogOutboundPort catalogOutboundPort;

    @Override
    public ProductMediaUploadOutboundResult handle(CreateStagedMediaUploadCommand command) {
        CreateStagedMediaUploadRecord record = new CreateStagedMediaUploadRecord(
                command.merchantId(),
                command.filename(),
                command.contentType(),
                command.sizeBytes()
        );
        return catalogOutboundPort.createStagedMediaUpload(record);
    }

    @Override
    public Class<CreateStagedMediaUploadCommand> getCommandType() {
        return CreateStagedMediaUploadCommand.class;
    }
}
