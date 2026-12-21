package com.merchant.application.port.inbound;

import com.merchant.application.model.write.ProvisionDefaultStorefrontCommand;
import com.merchant.application.model.write.ProvisionDefaultStorefrontResult;

public interface ProvisionDefaultStorefrontUseCase {
    ProvisionDefaultStorefrontResult execute(ProvisionDefaultStorefrontCommand command);
}

