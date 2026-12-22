package com.inventory.application.port.inbound;

import com.inventory.application.model.write.HomeDispatchResult;
import com.inventory.application.model.write.ProvisionHomeDispatchLocationCommand;

public interface ProvisionHomeDispatchLocationUseCase {
    HomeDispatchResult execute(ProvisionHomeDispatchLocationCommand command);
}
