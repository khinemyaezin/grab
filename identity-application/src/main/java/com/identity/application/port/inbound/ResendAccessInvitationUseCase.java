package com.identity.application.port.inbound;

import com.identity.application.model.write.AccessInvitationResult;
import com.identity.application.model.write.ResendAccessInvitationCommand;

public interface ResendAccessInvitationUseCase {
    AccessInvitationResult execute(ResendAccessInvitationCommand command);
}
