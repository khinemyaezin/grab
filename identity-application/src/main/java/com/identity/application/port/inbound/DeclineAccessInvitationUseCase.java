package com.identity.application.port.inbound;

import com.identity.application.model.write.AccessInvitationResult;
import com.identity.application.model.write.DeclineAccessInvitationCommand;

public interface DeclineAccessInvitationUseCase {
    AccessInvitationResult execute(DeclineAccessInvitationCommand command);
}
