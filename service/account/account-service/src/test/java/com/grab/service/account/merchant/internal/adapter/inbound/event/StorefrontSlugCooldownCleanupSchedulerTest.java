package com.grab.service.account.merchant.internal.adapter.inbound.event;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.scheduling.SingletonJob;
import com.grab.framework.scheduling.SingletonJobExecutor;
import com.merchant.application.model.write.PurgeExpiredStorefrontSlugCooldownsCommand;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StorefrontSlugCooldownCleanupSchedulerTest {

    @Test
    void cleanupExpiredCooldowns_dispatchesCommandThroughAccountCommandBus() {
        CommandBus commandBus = mock(CommandBus.class);
        SingletonJobExecutor executor = (SingletonJob job, Runnable task) -> {
            task.run();
            return true;
        };
        when(commandBus.dispatch(any(PurgeExpiredStorefrontSlugCooldownsCommand.class))).thenReturn(3);
        StorefrontSlugCooldownCleanupScheduler scheduler =
                new StorefrontSlugCooldownCleanupScheduler(commandBus, executor, 250);

        scheduler.cleanupExpiredCooldowns();

        ArgumentCaptor<PurgeExpiredStorefrontSlugCooldownsCommand> captor =
                ArgumentCaptor.forClass(PurgeExpiredStorefrontSlugCooldownsCommand.class);
        verify(commandBus).dispatch(captor.capture());
        assertThat(captor.getValue().batchSize()).isEqualTo(250);
        assertThat(captor.getValue().now()).isNotNull();
    }
}
