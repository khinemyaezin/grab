package com.catalog.application.port.inbound;

import com.grab.security.core.SecurityManifestPublicationQueryPort.PublicationStatus;

public interface GetCatalogSecurityManifestPublicationStatusUseCase {
    PublicationStatus execute();
}
