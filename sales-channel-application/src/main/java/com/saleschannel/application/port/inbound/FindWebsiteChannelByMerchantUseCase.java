package com.saleschannel.application.port.inbound;

import com.saleschannel.application.model.read.FindWebsiteChannelByMerchantQuery;
import com.saleschannel.application.model.read.SalesChannelResult;

import java.util.Optional;

public interface FindWebsiteChannelByMerchantUseCase {
    Optional<SalesChannelResult> execute(FindWebsiteChannelByMerchantQuery query);
}

