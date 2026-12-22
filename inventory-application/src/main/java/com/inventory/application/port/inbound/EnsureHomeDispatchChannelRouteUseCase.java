package com.inventory.application.port.inbound;

import com.inventory.application.model.write.EnsureHomeDispatchChannelRouteCommand;
import com.inventory.application.model.write.HomeDispatchResult;

public interface EnsureHomeDispatchChannelRouteUseCase {
    HomeDispatchResult execute(EnsureHomeDispatchChannelRouteCommand command);
}
