package com.inventory.application.port.inbound;

import com.grab.security.core.SecurityManifestPublicationQueryPort.PublicationStatus;

public interface GetInventorySecurityManifestPublicationStatusUseCase {
    PublicationStatus execute();
}
