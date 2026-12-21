package com.merchant.application.port.outbound;

import java.time.Instant;

public interface StorefrontSlugCooldownMaintenancePort {
    int purgeExpiredCooldowns(Instant now, int batchSize);
}
