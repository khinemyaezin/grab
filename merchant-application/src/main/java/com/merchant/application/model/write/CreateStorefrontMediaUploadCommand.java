package com.merchant.application.model.write;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.id.Id;

public record CreateStorefrontMediaUploadCommand(
        Id merchantId,
        Id storefrontId,
        String mediaType,
        String filename,
        String contentType,
        Long sizeBytes
) implements Command<StorefrontMediaUploadResult> {
}
