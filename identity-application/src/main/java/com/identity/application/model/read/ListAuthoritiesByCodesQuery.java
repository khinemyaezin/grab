package com.identity.application.model.read;

import com.grab.framework.cqrs.query.Query;

import java.util.List;
import java.util.Set;

public record ListAuthoritiesByCodesQuery(
        Set<String> authorityCodes
) implements Query<List<AssignableAuthorityView>> {
    public ListAuthoritiesByCodesQuery() {
        this(null);
    }
}
