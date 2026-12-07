package com.saleschannel.application.service;

import com.saleschannel.application.exception.SalesChannelServiceError;
import com.saleschannel.application.exception.SalesChannelServiceException;
import com.saleschannel.application.model.read.AssertPublicationTargetsQuery;
import com.saleschannel.application.model.read.CheckSalesChannelUsableQuery;
import com.saleschannel.application.model.read.CheckSalesChannelUsableResult;
import com.saleschannel.application.port.inbound.AssertPublicationTargetsUseCase;
import com.saleschannel.application.port.inbound.CheckSalesChannelUsableUseCase;

import java.util.List;
import java.util.Objects;

public class AssertPublicationTargetsService implements AssertPublicationTargetsUseCase {

    private final CheckSalesChannelUsableUseCase checkSalesChannelUsableUseCase;

    public AssertPublicationTargetsService(CheckSalesChannelUsableUseCase checkSalesChannelUsableUseCase) {
        this.checkSalesChannelUsableUseCase = Objects.requireNonNull(
                checkSalesChannelUsableUseCase,
                "checkSalesChannelUsableUseCase"
        );
    }

    @Override
    public void execute(AssertPublicationTargetsQuery query) {
        String merchantId = query.merchantId();
        List<String> salesChannelIds = query.salesChannelIds();
        if (salesChannelIds == null) {
            return;
        }
        for (String salesChannelId : salesChannelIds) {
            CheckSalesChannelUsableQuery singleQuery = new CheckSalesChannelUsableQuery(salesChannelId, merchantId);
            CheckSalesChannelUsableResult result = checkSalesChannelUsableUseCase.execute(singleQuery);
            if (result == null || !result.usable()) {
                SalesChannelServiceError.SalesChannelNotUsable error =
                        new SalesChannelServiceError.SalesChannelNotUsable(salesChannelId);
                String message = "Sales channel is not usable for publication: " + salesChannelId;
                throw new SalesChannelServiceException(error, message);
            }
        }
    }
}
