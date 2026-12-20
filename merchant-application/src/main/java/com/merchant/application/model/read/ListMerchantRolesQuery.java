package com.merchant.application.model.read;

import com.grab.framework.cqrs.query.PageableQueryRequest;
import com.grab.framework.cqrs.query.Query;
import com.grab.framework.id.Id;
import com.merchant.application.model.write.MerchantRoleResult;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public record ListMerchantRolesQuery(
        Id merchantId,
        String name,
        String code,
        String kind,
        Boolean active,
        Boolean assignable,
        String authorityCode,
        Pageable pageable,
        String scopeKey,
        String scopeId
) implements Query<Page<MerchantRoleResult>>, PageableQueryRequest {
    public ListMerchantRolesQuery {
        scopeKey = scopeKey == null || scopeKey.isBlank() ? null : scopeKey.trim();
        scopeId = scopeId == null || scopeId.isBlank() ? null : scopeId.trim();
    }
}
