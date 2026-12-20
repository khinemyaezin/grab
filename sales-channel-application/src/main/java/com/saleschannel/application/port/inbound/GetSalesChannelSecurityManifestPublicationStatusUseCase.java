package com.saleschannel.application.port.inbound;

import com.grab.security.core.SecurityManifestPublicationQueryPort.PublicationStatus;

public interface GetSalesChannelSecurityManifestPublicationStatusUseCase {
    PublicationStatus execute();
}
