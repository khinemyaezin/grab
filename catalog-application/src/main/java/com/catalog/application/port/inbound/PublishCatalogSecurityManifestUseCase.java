package com.catalog.application.port.inbound;

import com.grab.security.core.SecurityManifestPublicationPort.PublicationResult;
import com.catalog.application.model.write.PublishCatalogSecurityManifestCommand;

public interface PublishCatalogSecurityManifestUseCase {
    PublicationResult execute(PublishCatalogSecurityManifestCommand command);
}
