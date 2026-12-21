package com.grab.service.account.merchant.internal.adapter.inbound.event;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.inbox.ProcessedEventRepository;
import com.grab.outbox.infrastructure.inbox.AbstractIntegrationEventListener;
import com.grab.service.contract.event.account.merchant.StorefrontBrandingUpdatedIntegrationEvent;
import com.merchant.application.model.write.DeleteStorefrontMediaObjectsCommand;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.List;

@Component
public class StorefrontMediaCleanupEventListener extends AbstractIntegrationEventListener {

    private static final String CONSUMER = "merchant.cleanup-replaced-storefront-media";

    private final CommandBus commandBus;

    public StorefrontMediaCleanupEventListener(
            @Qualifier("accountCommandBus") CommandBus commandBus,
            @Qualifier("merchantTransactionManager") PlatformTransactionManager transactionManager,
            @Qualifier("merchantProcessedEventRepository") ProcessedEventRepository processedEvents
    ) {
        super(transactionManager, processedEvents);
        this.commandBus = commandBus;
    }

    @EventListener
    public void onStorefrontBrandingUpdated(StorefrontBrandingUpdatedIntegrationEvent event) {
        processDelivery(CONSUMER, () -> {
            List<String> replacedKeys = event.replacedMediaKeys();
            if (replacedKeys == null || replacedKeys.isEmpty()) {
                return;
            }
            commandBus.dispatch(new DeleteStorefrontMediaObjectsCommand(replacedKeys));
        });
    }
}
