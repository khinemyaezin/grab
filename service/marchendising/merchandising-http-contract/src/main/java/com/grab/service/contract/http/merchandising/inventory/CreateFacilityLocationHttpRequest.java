package com.grab.service.contract.http.merchandising.inventory;

public record CreateFacilityLocationHttpRequest(
        String merchantId,
        String code,
        String name,
        String type,
        String line1,
        String line2,
        String city,
        String state,
        String postalCode,
        String country,
        String createdBy
) {}
