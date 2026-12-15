package com.identity.application.model.read;

import com.grab.framework.cqrs.query.Query;
import com.identity.application.model.write.RoleResult;

import java.util.Optional;

public record FindAssignableRoleQuery(
        String roleCode
) implements Query<Optional<RoleResult>> {
}
