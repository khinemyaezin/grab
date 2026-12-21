package com.merchant.application.service;

import com.merchant.application.model.write.PurgeExpiredStorefrontSlugCooldownsCommand;
import com.merchant.application.port.inbound.PurgeExpiredStorefrontSlugCooldownsUseCase;
import com.merchant.application.port.outbound.StorefrontSlugCooldownMaintenancePort;
import lombok.RequiredArgsConstructor;

import java.time.Instant;

@RequiredArgsConstructor
public class PurgeExpiredStorefrontSlugCooldownsService implements PurgeExpiredStorefrontSlugCooldownsUseCase {

    private final StorefrontSlugCooldownMaintenancePort maintenancePort;

    @Override
    public int execute(PurgeExpiredStorefrontSlugCooldownsCommand command) {
        Instant now = command.now() == null ? Instant.now() : command.now();
        int batchSize = Math.max(command.batchSize(), 1);
        return maintenancePort.purgeExpiredCooldowns(now, batchSize);
    }
}
