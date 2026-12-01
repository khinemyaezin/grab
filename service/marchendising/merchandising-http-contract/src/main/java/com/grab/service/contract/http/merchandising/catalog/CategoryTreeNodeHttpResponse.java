package com.grab.service.contract.http.merchandising.catalog;

import java.util.List;

public record CategoryTreeNodeHttpResponse(
        String id,
        String name,
        String parentId,
        List<CategoryTreeNodeHttpResponse> children
) {}
