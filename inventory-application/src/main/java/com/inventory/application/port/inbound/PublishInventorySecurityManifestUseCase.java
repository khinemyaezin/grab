package com.inventory.application.port.inbound;

import com.grab.security.core.SecurityManifestPublicationPort.PublicationResult;
import com.inventory.application.model.write.PublishInventorySecurityManifestCommand;

public interface PublishInventorySecurityManifestUseCase {
    PublicationResult execute(PublishInventorySecurityManifestCommand command);
}
