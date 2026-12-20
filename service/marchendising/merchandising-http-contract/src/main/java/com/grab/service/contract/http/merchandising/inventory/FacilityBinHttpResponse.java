package com.grab.service.contract.http.merchandising.inventory;

public record FacilityBinHttpResponse(
        String id,
        String zoneId,
        String code,
        String name,
        Integer maxCapacity,
        boolean active
) {}
