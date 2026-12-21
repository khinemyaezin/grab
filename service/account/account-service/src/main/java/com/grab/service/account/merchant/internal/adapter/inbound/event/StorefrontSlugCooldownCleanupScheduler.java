package com.grab.service.account.merchant.internal.adapter.inbound.event;

import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.framework.scheduling.SingletonJob;
import com.grab.framework.scheduling.SingletonJobExecutor;
import com.grab.scheduling.infrastructure.ClusterSingletonJob;
import com.grab.service.account.merchant.internal.config.MerchantTransactional;
import com.merchant.application.port.outbound.StorefrontSlugCooldownMaintenancePort;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

@Component
public class StorefrontSlugCooldownCleanupScheduler {

    private static final String CLEANUP_JOB_NAME = "merchant.storefront.slug-cooldown-cleanup";
    private static final SingletonJob CLEANUP_JOB = new SingletonJob(
            CLEANUP_JOB_NAME,
            Duration.ofMinutes(10),
            Duration.ofMinutes(1)
    );
    private static final Logger log = Loggers.getLogger(StorefrontSlugCooldownCleanupScheduler.class);

    private final StorefrontSlugCooldownMaintenancePort maintenancePort;
    private final SingletonJobExecutor singletonJobExecutor;
    private final int batchSize;

    public StorefrontSlugCooldownCleanupScheduler(
            StorefrontSlugCooldownMaintenancePort maintenancePort,
            @Qualifier("merchantSingletonJobExecutor") SingletonJobExecutor singletonJobExecutor,
            @Value("${merchant.storefront.slug-cooldown-cleanup.batch-size:500}") int batchSize
    ) {
        this.maintenancePort = maintenancePort;
        this.singletonJobExecutor = singletonJobExecutor;
        this.batchSize = batchSize;
    }

    @ClusterSingletonJob(CLEANUP_JOB_NAME)
    @Scheduled(fixedDelayString = "${merchant.storefront.slug-cooldown-cleanup.fixed-delay-ms:86400000}")
    public void cleanupExpiredCooldowns() {
        singletonJobExecutor.execute(CLEANUP_JOB, this::purgeBatch);
    }

    @MerchantTransactional
    public void purgeBatch() {
        Instant now = Instant.now();
        int purged = maintenancePort.purgeExpiredCooldowns(now, batchSize);
        if (purged > 0) {
            log.info("Purged {} expired storefront slug cooldown entries", purged);
        }
    }
}
