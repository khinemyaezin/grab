package com.inventory.application.port.inbound;

import com.inventory.application.model.read.AssertChannelStockPathsQuery;

public interface AssertChannelStockPathsUseCase {

    void execute(AssertChannelStockPathsQuery query);
}
