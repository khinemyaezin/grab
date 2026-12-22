package com.grab.service.contract.http.merchandising.inventory;

public record HomeDispatchLocationHttpResponse(
        String locationId,
        String code,
        String name,
        boolean active,
        boolean routedToWebsite
) {
}
