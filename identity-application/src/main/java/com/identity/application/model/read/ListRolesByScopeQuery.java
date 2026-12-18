package com.identity.application.model.read;

import com.grab.framework.cqrs.query.Query;

import java.util.List;

public record ListRolesByScopeQuery(
        String scopeKey,
        String scopeId
) implements Query<List<ListRolesResult>> {
}
