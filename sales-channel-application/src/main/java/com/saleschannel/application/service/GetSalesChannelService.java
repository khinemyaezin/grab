package com.saleschannel.application.service;

import com.grab.framework.id.IdGenerator;
import com.saleschannel.application.exception.SalesChannelServiceError;
import com.saleschannel.application.exception.SalesChannelServiceException;
import com.saleschannel.application.model.read.GetSalesChannelQuery;
import com.saleschannel.application.model.read.SalesChannelResult;
import com.saleschannel.application.model.read.SalesChannelView;
import com.saleschannel.application.port.inbound.GetSalesChannelUseCase;
import com.saleschannel.application.port.outbound.SalesChannelQueryPort;
import com.saleschannel.application.port.outbound.SalesChannelRegionCurrencyPort;
import com.saleschannel.application.port.outbound.SalesChannelRegionCurrencyPort.RegionCurrency;
import com.saleschannel.domain.enums.ChannelOwner;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

@RequiredArgsConstructor
public class GetSalesChannelService implements GetSalesChannelUseCase {

    private final SalesChannelQueryPort salesChannelQueryPort;
    private final SalesChannelRegionCurrencyPort regionCurrencyPort;
    private final IdGenerator idGenerator;

    @Override
    public SalesChannelResult execute(GetSalesChannelQuery query) {
        SalesChannelView view = salesChannelQueryPort.findById(query.salesChannelId())
                .filter(channel -> visibleToMerchant(channel, query.merchantId()))
                .orElseThrow(() -> new SalesChannelServiceException(
                        new SalesChannelServiceError.ChannelNotFound(query.salesChannelId()),
                        "Sales channel not found"
                ));
        Optional<RegionCurrency> currencyOpt =
                regionCurrencyPort.findDefaultRegionCurrency(idGenerator.convertIdFrom(view.id()));
        return new SalesChannelResult(
                view.id(),
                view.name(),
                view.type() == null ? null : view.type().name(),
                view.owner() == null ? null : view.owner().name(),
                view.merchantId(),
                view.status() == null ? null : view.status().name(),
                currencyOpt.map(RegionCurrency::regionName).orElse(null),
                currencyOpt.map(RegionCurrency::currencyCode).orElse(null)
        );
    }

    private boolean visibleToMerchant(SalesChannelView view, String merchantId) {
        return view.owner() == ChannelOwner.PLATFORM
                || (merchantId != null && merchantId.equals(view.merchantId()));
    }
}
