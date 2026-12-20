package com.merchant.application.model.read;

import com.grab.framework.cqrs.query.Query;
import com.grab.framework.id.Id;

import java.util.List;
import java.util.Set;

public record ListAssignableMerchantAuthoritiesQuery(
        Id merchantId,
        Set<String> actorAuthorities
) implements Query<List<AssignableMerchantAuthorityResult>> {
    public ListAssignableMerchantAuthoritiesQuery {
        actorAuthorities = actorAuthorities == null ? Set.of() : Set.copyOf(actorAuthorities);
    }
}
