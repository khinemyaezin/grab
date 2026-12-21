package com.merchant.application.port.inbound;

import com.merchant.application.model.write.CreateStorefrontMediaUploadCommand;
import com.merchant.application.model.write.StorefrontMediaUploadResult;

public interface CreateStorefrontMediaUploadUseCase {
    StorefrontMediaUploadResult execute(CreateStorefrontMediaUploadCommand command);
}
