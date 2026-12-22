package com.saleschannel.domain.policy;

import com.saleschannel.domain.enums.ChannelType;

import java.util.Locale;

public final class SalesChannelWebsitePolicy {

    public boolean isMerchantWebsite(String type, String merchantId) {
        if (type == null || type.isBlank()) {
            return false;
        }
        if (merchantId == null || merchantId.isBlank()) {
            return false;
        }
        String trimmed = type.trim();
        String normalized = trimmed.toUpperCase(Locale.ROOT);
        String websiteType = ChannelType.WEBSITE.name();
        return websiteType.equals(normalized);
    }
}
