package com.merchant.application.port.inbound;

import com.merchant.application.model.write.DeleteStorefrontMediaObjectsCommand;

public interface DeleteStorefrontMediaObjectsUseCase {
    void execute(DeleteStorefrontMediaObjectsCommand command);
}
