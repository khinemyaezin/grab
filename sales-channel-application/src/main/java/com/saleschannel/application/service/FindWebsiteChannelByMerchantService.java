package com.saleschannel.application.service;

import com.grab.framework.id.Id;
import com.saleschannel.application.model.read.FindWebsiteChannelByMerchantQuery;
import com.saleschannel.application.model.read.SalesChannelResult;
import com.saleschannel.application.model.read.SalesChannelView;
import com.saleschannel.application.port.inbound.FindWebsiteChannelByMerchantUseCase;
import com.saleschannel.application.port.outbound.SalesChannelQueryPort;

import java.util.Optional;

public class FindWebsiteChannelByMerchantService implements FindWebsiteChannelByMerchantUseCase {
    private final SalesChannelQueryPort salesChannelQueryPort;

    public FindWebsiteChannelByMerchantService(SalesChannelQueryPort salesChannelQueryPort) {
        this.salesChannelQueryPort = salesChannelQueryPort;
    }

    @Override
    public Optional<SalesChannelResult> execute(FindWebsiteChannelByMerchantQuery query) {
        Id merchantId = query.merchantId();
        if (merchantId == null) {
            return Optional.empty();
        }
        String merchantIdValue = merchantId.getValue();
        Optional<SalesChannelView> found = salesChannelQueryPort.findWebsiteByMerchantId(merchantIdValue);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        SalesChannelView view = found.get();
        SalesChannelResult result = new SalesChannelResult(
                view.id(),
                view.name(),
                view.type().name(),
                view.owner().name(),
                view.merchantId(),
                view.status().name()
        );
        return Optional.of(result);
    }
}
