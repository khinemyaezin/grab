package com.grab.service.contract.http.account.identity;

import java.util.List;

public record RolePageHttpResponse(
        List<RoleItemHttpResponse> content,
        int page,
        int size,
        long totalElements
) {}
