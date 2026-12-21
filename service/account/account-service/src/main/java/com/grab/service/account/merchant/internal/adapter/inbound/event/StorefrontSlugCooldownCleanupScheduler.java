package com.grab.service.account.merchant.internal.adapter.inbound.event;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.framework.scheduling.SingletonJob;
import com.grab.framework.scheduling.SingletonJobExecutor;
import com.grab.scheduling.infrastructure.ClusterSingletonJob;
import com.merchant.application.model.write.PurgeExpiredStorefrontSlugCooldownsCommand;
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

    private final CommandBus commandBus;
    private final SingletonJobExecutor singletonJobExecutor;
    private final int batchSize;

    public StorefrontSlugCooldownCleanupScheduler(
            @Qualifier("accountCommandBus") CommandBus commandBus,
            @Qualifier("merchantSingletonJobExecutor") SingletonJobExecutor singletonJobExecutor,
            @Value("${merchant.storefront.slug-cooldown-cleanup.batch-size:500}") int batchSize
    ) {
        this.commandBus = commandBus;
        this.singletonJobExecutor = singletonJobExecutor;
        this.batchSize = batchSize;
    }

    @ClusterSingletonJob(CLEANUP_JOB_NAME)
    @Scheduled(fixedDelayString = "${merchant.storefront.slug-cooldown-cleanup.fixed-delay-ms:86400000}")
    public void cleanupExpiredCooldowns() {
        singletonJobExecutor.execute(CLEANUP_JOB, this::purgeBatch);
    }

    private void purgeBatch() {
        PurgeExpiredStorefrontSlugCooldownsCommand command =
                new PurgeExpiredStorefrontSlugCooldownsCommand(Instant.now(), batchSize);
        Integer purged = commandBus.dispatch(command);
        if (purged != null && purged > 0) {
            log.info("Purged {} expired storefront slug cooldown entries", purged);
        }
    }
}
