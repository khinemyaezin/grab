package com.grab.discovery.application.port.inbound;

import com.grab.discovery.application.model.write.SyncDiscoveryMerchantProfileCommand;

public interface SyncDiscoveryMerchantProfileUseCase {
    void execute(SyncDiscoveryMerchantProfileCommand command);
}
