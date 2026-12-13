package com.identity.application.port.inbound;

import com.grab.security.core.SecurityManifestPublicationQueryPort.PublicationStatus;

public interface GetIdentitySecurityManifestPublicationStatusUseCase {
    PublicationStatus execute();
}
