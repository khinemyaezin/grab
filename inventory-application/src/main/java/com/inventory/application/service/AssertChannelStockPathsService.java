package com.inventory.application.service;

import com.inventory.application.exception.InventoryServiceError;
import com.inventory.application.exception.InventoryServiceException;
import com.inventory.application.model.read.AssertChannelStockPathsQuery;
import com.inventory.application.model.read.CheckChannelStockPathQuery;
import com.inventory.application.model.read.CheckChannelStockPathResult;
import com.inventory.application.port.inbound.AssertChannelStockPathsUseCase;
import com.inventory.application.port.inbound.CheckChannelStockPathUseCase;

import java.util.List;
import java.util.Objects;

public class AssertChannelStockPathsService implements AssertChannelStockPathsUseCase {

    private final CheckChannelStockPathUseCase checkChannelStockPathUseCase;

    public AssertChannelStockPathsService(CheckChannelStockPathUseCase checkChannelStockPathUseCase) {
        this.checkChannelStockPathUseCase = Objects.requireNonNull(
                checkChannelStockPathUseCase,
                "checkChannelStockPathUseCase"
        );
    }

    @Override
    public void execute(AssertChannelStockPathsQuery query) {
        List<String> trackedSkus = query.trackedSkus();
        if (trackedSkus == null || trackedSkus.isEmpty()) {
            return;
        }
        String merchantId = query.merchantId();
        List<String> salesChannelIds = query.salesChannelIds();
        if (salesChannelIds == null) {
            return;
        }
        for (String salesChannelId : salesChannelIds) {
            CheckChannelStockPathQuery singleQuery = new CheckChannelStockPathQuery(merchantId, salesChannelId);
            CheckChannelStockPathResult result = checkChannelStockPathUseCase.execute(singleQuery);
            if (result == null || !result.routeExists()) {
                InventoryServiceError.ChannelStockPathMissing error =
                        new InventoryServiceError.ChannelStockPathMissing(salesChannelId);
                throw new InventoryServiceException(error);
            }
        }
    }
}
