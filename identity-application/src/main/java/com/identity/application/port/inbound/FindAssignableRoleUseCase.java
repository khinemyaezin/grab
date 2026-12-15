package com.identity.application.port.inbound;

import com.identity.application.model.read.FindAssignableRoleQuery;
import com.identity.application.model.write.RoleResult;

import java.util.Optional;

public interface FindAssignableRoleUseCase {
    Optional<RoleResult> execute(FindAssignableRoleQuery query);
}
