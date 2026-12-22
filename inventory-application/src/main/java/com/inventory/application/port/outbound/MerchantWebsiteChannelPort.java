package com.inventory.application.port.outbound;

import java.util.Optional;

public interface MerchantWebsiteChannelPort {

    void recordWebsiteChannel(String merchantId, String salesChannelId);

    Optional<String> findWebsiteChannelId(String merchantId);
}
