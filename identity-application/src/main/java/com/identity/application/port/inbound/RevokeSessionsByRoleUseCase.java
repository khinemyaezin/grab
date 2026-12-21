package com.identity.application.port.inbound;

import com.identity.application.model.write.RevokeSessionsByRoleCommand;

public interface RevokeSessionsByRoleUseCase {
    void execute(RevokeSessionsByRoleCommand command);
}
