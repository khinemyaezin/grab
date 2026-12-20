package com.grab.service.contract.http.merchandising.inventory;

public record CreateFacilityBinHttpRequest(
        String code,
        String name,
        Integer maxCapacity,
        String actorId,
        String scopeKey,
        String scopeId
) {}
