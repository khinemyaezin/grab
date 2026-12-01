package com.grab.service.contract.http.merchandising.inventory;

public record FacilityLocationHttpResponse(
        String id,
        String merchantId,
        String code,
        String name,
        String type,
        boolean active
) {}
