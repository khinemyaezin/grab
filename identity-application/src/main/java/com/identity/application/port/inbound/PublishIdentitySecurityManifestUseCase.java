package com.identity.application.port.inbound;

import com.grab.security.core.SecurityManifestPublicationPort.PublicationResult;
import com.identity.application.model.write.PublishIdentitySecurityManifestCommand;

public interface PublishIdentitySecurityManifestUseCase {
    PublicationResult execute(PublishIdentitySecurityManifestCommand command);
}
