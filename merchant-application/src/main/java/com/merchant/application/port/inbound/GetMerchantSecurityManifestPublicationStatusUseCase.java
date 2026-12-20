package com.merchant.application.port.inbound;

import com.grab.security.core.SecurityManifestPublicationQueryPort.PublicationStatus;

public interface GetMerchantSecurityManifestPublicationStatusUseCase {
    PublicationStatus execute();
}
