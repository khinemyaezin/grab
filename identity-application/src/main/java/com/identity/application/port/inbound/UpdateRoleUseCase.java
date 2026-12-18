package com.identity.application.port.inbound;

import com.identity.application.model.write.RoleResult;
import com.identity.application.model.write.UpdateRoleCommand;

public interface UpdateRoleUseCase {
    RoleResult execute(UpdateRoleCommand command);
}

