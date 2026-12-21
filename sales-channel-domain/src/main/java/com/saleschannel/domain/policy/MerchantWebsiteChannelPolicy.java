package com.saleschannel.domain.policy;

import java.util.Locale;
import java.util.Set;

public final class MerchantWebsiteChannelPolicy {
    private static final Set<String> SUPPORTED_MERCHANT_TYPES = Set.of("THIRD_PARTY", "C2C_SELLER");

    public boolean supportsAutomaticProvisioning(String merchantType) {
        if (merchantType == null || merchantType.isBlank()) {
            return true;
        }
        String trimmed = merchantType.trim();
        String normalized = trimmed.toUpperCase(Locale.ROOT);
        return SUPPORTED_MERCHANT_TYPES.contains(normalized);
    }
}
