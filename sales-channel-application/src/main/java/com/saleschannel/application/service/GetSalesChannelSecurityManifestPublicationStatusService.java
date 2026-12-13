package com.saleschannel.application.service;

import com.grab.security.core.SecurityManifestPublicationQueryPort;
import com.grab.security.core.SecurityManifestPublicationQueryPort.PublicationStatus;
import com.saleschannel.application.port.inbound.GetSalesChannelSecurityManifestPublicationStatusUseCase;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class GetSalesChannelSecurityManifestPublicationStatusService implements GetSalesChannelSecurityManifestPublicationStatusUseCase {
    private final SecurityManifestPublicationQueryPort publication;

    @Override
    public PublicationStatus execute() {
        return publication.status("saleschannel");
    }
}
