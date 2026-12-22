package com.grab.service.contract.http.merchandising.inventory;

public record EnsureHomeDispatchHttpRequest(
        String merchantId,
        String websiteSalesChannelId,
        String addressLine1,
        String addressLine2,
        String addressCity,
        String addressRegion,
        String addressPostalCode,
        String addressCountryCode
) {
}
