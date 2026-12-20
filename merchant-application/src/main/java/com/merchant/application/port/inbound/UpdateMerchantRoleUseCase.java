package com.merchant.application.port.inbound;

import com.merchant.application.model.write.MerchantRoleResult;
import com.merchant.application.model.write.UpdateMerchantRoleCommand;

public interface UpdateMerchantRoleUseCase {
    MerchantRoleResult execute(UpdateMerchantRoleCommand command);
}

