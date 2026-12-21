package com.saleschannel.application.service;

import com.grab.framework.id.IdGenerator;
import com.saleschannel.application.model.read.ListSalesChannelsQuery;
import com.saleschannel.application.model.read.SalesChannelQueryCriteria;
import com.saleschannel.application.model.read.SalesChannelResult;
import com.saleschannel.application.model.read.SalesChannelView;
import com.saleschannel.application.port.inbound.ListSalesChannelsUseCase;
import com.saleschannel.application.port.outbound.SalesChannelQueryPort;
import com.saleschannel.application.port.outbound.SalesChannelRegionCurrencyPort;
import com.saleschannel.application.port.outbound.SalesChannelRegionCurrencyPort.RegionCurrency;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;

import java.util.Optional;

@RequiredArgsConstructor
public class ListSalesChannelsService implements ListSalesChannelsUseCase {

    private final SalesChannelQueryPort salesChannelQueryPort;
    private final SalesChannelRegionCurrencyPort regionCurrencyPort;
    private final IdGenerator idGenerator;

    @Override
    public Page<SalesChannelResult> execute(ListSalesChannelsQuery query) {
        return salesChannelQueryPort
                .list(new SalesChannelQueryCriteria(query.merchantId()), query.pageable())
                .map(this::toResult);
    }

    private SalesChannelResult toResult(SalesChannelView view) {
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
}
