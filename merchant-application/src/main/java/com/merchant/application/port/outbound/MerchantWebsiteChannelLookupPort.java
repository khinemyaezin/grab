package com.merchant.application.port.outbound;

import com.grab.framework.id.Id;

import java.util.Optional;

public interface MerchantWebsiteChannelLookupPort {
    Optional<Id> findWebsiteChannelIdByMerchantId(Id merchantId);
}

