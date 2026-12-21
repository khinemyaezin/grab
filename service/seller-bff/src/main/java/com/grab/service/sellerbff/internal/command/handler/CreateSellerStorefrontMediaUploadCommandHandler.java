package com.grab.service.sellerbff.internal.command.handler;

import com.grab.framework.cqrs.command.CommandHandler;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.CreateSellerStorefrontMediaUploadCommand;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.CreateStorefrontMediaUploadRecord;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.StorefrontMediaUploadOutboundResult;
import org.springframework.stereotype.Component;

@Component
public class CreateSellerStorefrontMediaUploadCommandHandler
        implements CommandHandler<CreateSellerStorefrontMediaUploadCommand, StorefrontMediaUploadOutboundResult> {

    private final SellerMerchantOutboundPort outboundPort;

    public CreateSellerStorefrontMediaUploadCommandHandler(SellerMerchantOutboundPort outboundPort) {
        this.outboundPort = outboundPort;
    }

    @Override
    public StorefrontMediaUploadOutboundResult handle(CreateSellerStorefrontMediaUploadCommand command) {
        CreateStorefrontMediaUploadRecord record = new CreateStorefrontMediaUploadRecord(
                command.merchantId(),
                command.storefrontId(),
                command.mediaType(),
                command.filename(),
                command.contentType(),
                command.sizeBytes()
        );
        return outboundPort.createStorefrontMediaUpload(record);
    }

    @Override
    public Class<CreateSellerStorefrontMediaUploadCommand> getCommandType() {
        return CreateSellerStorefrontMediaUploadCommand.class;
    }
}
