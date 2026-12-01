package com.grab.service.contract.http.merchandising.pricing;

import java.time.Instant;

public record CreatePriceListHttpRequest(
        String title,
        String description,
        String type,
        Instant startsAt,
        Instant endsAt
) {}
