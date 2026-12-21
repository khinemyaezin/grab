package com.grab.service.account.identity.internal.adapter.inbound.event;

import com.grab.service.contract.event.account.merchant.MerchantApplicationStartedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantProfileUpdatedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.StorefrontBrandingUpdatedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.StorefrontCreatedIntegrationEvent;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.inbox.ProcessedEventRepository;
import com.grab.outbox.infrastructure.inbox.AbstractIntegrationEventListener;
import com.identity.application.model.write.UpdateScopeDisplayCommand;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;

@Component
public class MerchantScopeDisplayProjectionListener extends AbstractIntegrationEventListener {
    private static final String CONSUMER = "identity.project-merchant-scope-display";
    private static final String MERCHANT_ACCOUNT_SCOPE = "merchant.account";
    private static final String MERCHANT_STOREFRONT_SCOPE = "merchant.storefront";

    private final CommandBus commandBus;
    private final IdGenerator ids;

    public MerchantScopeDisplayProjectionListener(
            @Qualifier("accountCommandBus") CommandBus commandBus,
            IdGenerator ids,
            @Qualifier("identityTransactionManager") PlatformTransactionManager transactionManager,
            @Qualifier("identityProcessedEventRepository") ProcessedEventRepository processedEvents
    ) {
        super(transactionManager, processedEvents);
        this.commandBus = commandBus;
        this.ids = ids;
    }

    @EventListener
    public void onMerchantApplicationStarted(MerchantApplicationStartedIntegrationEvent event) {
        processDelivery(CONSUMER, () -> {
            String merchantId = event.merchantId();
            String name = event.merchantName();
            long revision = event.aggregateVersion();
            updateDisplay(MERCHANT_ACCOUNT_SCOPE, merchantId, name, null, revision);
        });
    }

    @EventListener
    public void onMerchantProfileUpdated(MerchantProfileUpdatedIntegrationEvent event) {
        processDelivery(CONSUMER, () -> {
            String merchantId = event.merchantId();
            String name = event.merchantName();
            long revision = event.aggregateVersion();
            updateDisplay(MERCHANT_ACCOUNT_SCOPE, merchantId, name, null, revision);
        });
    }

    @EventListener
    public void onStorefrontCreated(StorefrontCreatedIntegrationEvent event) {
        processDelivery(CONSUMER, () -> {
            String storefrontId = event.storefrontId();
            String name = event.name();
            String slug = event.slug();
            long revision = event.version();
            updateDisplay(MERCHANT_STOREFRONT_SCOPE, storefrontId, name, slug, revision);
        });
    }

    @EventListener
    public void onStorefrontBrandingUpdated(StorefrontBrandingUpdatedIntegrationEvent event) {
        processDelivery(CONSUMER, () -> {
            String storefrontId = event.storefrontId();
            String name = event.name();
            String slug = event.slug();
            long revision = event.aggregateVersion();
            updateDisplay(MERCHANT_STOREFRONT_SCOPE, storefrontId, name, slug, revision);
        });
    }

    private void updateDisplay(
            String scopeKey,
            String scopeIdValue,
            String title,
            String subtitle,
            Long sourceRevision
    ) {
        if (scopeIdValue == null || scopeIdValue.isBlank()) {
            return;
        }
        if (title == null || title.isBlank()) {
            return;
        }
        Id scopeId = ids.convertIdFrom(scopeIdValue);
        UpdateScopeDisplayCommand command = new UpdateScopeDisplayCommand(
                scopeKey,
                scopeId,
                title,
                subtitle,
                sourceRevision
        );
        commandBus.dispatch(command);
    }
}
