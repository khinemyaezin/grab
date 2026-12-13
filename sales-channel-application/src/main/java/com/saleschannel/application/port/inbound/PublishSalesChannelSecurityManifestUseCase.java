package com.saleschannel.application.port.inbound;

import com.grab.security.core.SecurityManifestPublicationPort.PublicationResult;
import com.saleschannel.application.model.write.PublishSalesChannelSecurityManifestCommand;

public interface PublishSalesChannelSecurityManifestUseCase {
    PublicationResult execute(PublishSalesChannelSecurityManifestCommand command);
}
