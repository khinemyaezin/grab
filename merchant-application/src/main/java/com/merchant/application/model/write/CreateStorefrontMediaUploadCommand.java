package com.merchant.application.model.write;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.id.Id;
import com.merchant.domain.valueobject.StorefrontMediaType;

public record CreateStorefrontMediaUploadCommand(
        Id merchantId,
        Id storefrontId,
        StorefrontMediaType mediaType,
        String filename,
        String contentType,
        Long sizeBytes
) implements Command<StorefrontMediaUploadResult> {
}
