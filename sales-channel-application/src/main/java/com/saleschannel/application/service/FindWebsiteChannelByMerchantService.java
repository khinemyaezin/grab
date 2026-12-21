package com.saleschannel.application.service;

import com.grab.framework.id.IdGenerator;
import com.saleschannel.application.model.read.FindWebsiteChannelByMerchantQuery;
import com.saleschannel.application.model.read.SalesChannelResult;
import com.saleschannel.application.model.read.SalesChannelView;
import com.saleschannel.application.port.inbound.FindWebsiteChannelByMerchantUseCase;
import com.saleschannel.application.port.outbound.SalesChannelQueryPort;
import com.saleschannel.application.port.outbound.SalesChannelRegionCurrencyPort;
import com.saleschannel.application.port.outbound.SalesChannelRegionCurrencyPort.RegionCurrency;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

@RequiredArgsConstructor
public class FindWebsiteChannelByMerchantService implements FindWebsiteChannelByMerchantUseCase {
    private final SalesChannelQueryPort salesChannelQueryPort;
    private final SalesChannelRegionCurrencyPort regionCurrencyPort;
    private final IdGenerator idGenerator;

    @Override
    public Optional<SalesChannelResult> execute(FindWebsiteChannelByMerchantQuery query) {
        if (query.merchantId() == null) {
            return Optional.empty();
        }
        return salesChannelQueryPort.findWebsiteByMerchantId(query.merchantId().getValue())
                .map(this::toResult);
    }

    private SalesChannelResult toResult(SalesChannelView view) {
        Optional<RegionCurrency> currencyOpt =
                regionCurrencyPort.findDefaultRegionCurrency(idGenerator.convertIdFrom(view.id()));
        return new SalesChannelResult(
                view.id(),
                view.name(),
                view.type().name(),
                view.owner().name(),
                view.merchantId(),
                view.status().name(),
                currencyOpt.map(RegionCurrency::regionName).orElse(null),
                currencyOpt.map(RegionCurrency::currencyCode).orElse(null)
        );
    }
}
