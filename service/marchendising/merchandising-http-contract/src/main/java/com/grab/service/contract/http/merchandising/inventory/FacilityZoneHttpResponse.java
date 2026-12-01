package com.grab.service.contract.http.merchandising.inventory;

public record FacilityZoneHttpResponse(
        String id,
        String locationId,
        String code,
        String name,
        String type,
        boolean active
) {}
