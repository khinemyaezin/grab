package com.grab.service.contract.http.merchandising.inventory;

import java.util.List;

public record FacilityLocationPageHttpResponse(
        List<FacilityLocationHttpResponse> content,
        int page,
        int size,
        long totalElements
) {}
