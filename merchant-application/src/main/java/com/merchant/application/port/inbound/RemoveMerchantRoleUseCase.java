package com.merchant.application.port.inbound;

import com.merchant.application.model.write.RemoveMerchantRoleCommand;

public interface RemoveMerchantRoleUseCase {
    void execute(RemoveMerchantRoleCommand command);
}

