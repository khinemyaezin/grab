package com.merchant.application.port.inbound;

import com.merchant.application.model.write.CreateMerchantRoleCommand;
import com.merchant.application.model.write.MerchantRoleResult;

public interface CreateMerchantRoleUseCase {
    MerchantRoleResult execute(CreateMerchantRoleCommand command);
}

