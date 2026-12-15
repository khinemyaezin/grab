package com.identity.application.model.read;

import com.grab.framework.cqrs.query.Query;

import java.util.Map;
import java.util.Set;

public record FindUsersByIdsQuery(
        Set<String> userIds
) implements Query<Map<String, IdentityUserSummary>> {
}
