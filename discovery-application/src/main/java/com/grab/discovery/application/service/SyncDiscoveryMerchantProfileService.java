package com.grab.discovery.application.service;

import com.grab.discovery.application.model.write.SyncDiscoveryMerchantProfileCommand;
import com.grab.discovery.application.port.inbound.SyncDiscoveryMerchantProfileUseCase;
import com.grab.discovery.application.port.outbound.MerchantProfilePort;
import lombok.RequiredArgsConstructor;

import java.time.Instant;

@RequiredArgsConstructor
public class SyncDiscoveryMerchantProfileService implements SyncDiscoveryMerchantProfileUseCase {

    private final MerchantProfilePort merchantProfiles;

    @Override
    public void execute(SyncDiscoveryMerchantProfileCommand command) {
        if (command == null || command.merchantId() == null) {
            return;
        }
        String sellerType = command.sellerType();
        if (sellerType == null || sellerType.isBlank()) {
            return;
        }
        Instant occurredAt = command.occurredAt() == null ? Instant.now() : command.occurredAt();
        merchantProfiles.upsertSellerType(command.merchantId(), sellerType.trim(), occurredAt);
    }
}
