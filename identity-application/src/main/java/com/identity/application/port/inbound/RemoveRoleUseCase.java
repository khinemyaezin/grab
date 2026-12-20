package com.identity.application.port.inbound;

import com.identity.application.model.write.RemoveRoleCommand;

public interface RemoveRoleUseCase {
    void execute(RemoveRoleCommand command);
}

