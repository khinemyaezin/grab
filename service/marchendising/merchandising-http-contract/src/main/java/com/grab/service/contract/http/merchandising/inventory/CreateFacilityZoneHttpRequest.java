package com.grab.service.contract.http.merchandising.inventory;

public record CreateFacilityZoneHttpRequest(
        String code,
        String name,
        String type,
        String actorId,
        String scopeKey,
        String scopeId
) {}
