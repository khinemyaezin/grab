package com.grab.service.account.merchant.internal.adapter.inbound.event;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.exception.MessageSource;
import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.inbox.ProcessedEventRepository;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.outbox.infrastructure.inbox.AbstractIntegrationEventListener;
import com.grab.service.contract.event.account.merchant.MerchantApprovedIntegrationEvent;
import com.merchant.application.model.write.ProvisionDefaultStorefrontCommand;
import com.merchant.application.model.write.ProvisionDefaultStorefrontResult;
import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.service.StorefrontSlugGenerator;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Component
public class MerchantApprovedStorefrontEventListener extends AbstractIntegrationEventListener {
    private static final Logger log = Loggers.getLogger(MerchantApprovedStorefrontEventListener.class);
    private static final String CONSUMER_KEY = "merchant.provision-default-storefront";
    private static final int MAX_FALLBACK_ATTEMPTS = 5;
    private static final int MAX_TOTAL_ATTEMPTS = StorefrontSlugGenerator.MAX_DETERMINISTIC_ATTEMPTS + MAX_FALLBACK_ATTEMPTS;

    private final CommandBus commandBus;
    private final IdGenerator idGenerator;

    public MerchantApprovedStorefrontEventListener(
            @Qualifier("accountCommandBus") CommandBus commandBus,
            IdGenerator idGenerator,
            @Qualifier("merchantTransactionManager") PlatformTransactionManager transactionManager,
            @Qualifier("merchantProcessedEventRepository") ProcessedEventRepository processedEvents
    ) {
        super(transactionManager, processedEvents);
        this.commandBus = commandBus;
        this.idGenerator = idGenerator;
    }

    @EventListener
    public void onMerchantApproved(MerchantApprovedIntegrationEvent event) {
        processDelivery(CONSUMER_KEY, () -> provisionWithRetry(event));
    }

    private void provisionWithRetry(MerchantApprovedIntegrationEvent event) {
        String eventMerchantId = event.merchantId();
        Id merchantId = idGenerator.convertIdFrom(eventMerchantId);
        String merchantType = event.merchantType();
        Instant occurredAt = event.occurredAt();

        for (int attempt = 0; attempt <= MAX_TOTAL_ATTEMPTS; attempt++) {
            String fallbackSuffix = createFallbackSuffix(attempt);
            ProvisionDefaultStorefrontCommand command = new ProvisionDefaultStorefrontCommand(
                    merchantId,
                    merchantType,
                    attempt,
                    fallbackSuffix,
                    occurredAt
            );
            try {
                ProvisionDefaultStorefrontResult result = commandBus.dispatch(command);
                if (!result.slugCollision()) {
                    return;
                }
                log.info("Slug collision detected for merchant {} on attempt {}; retrying",
                        eventMerchantId, attempt);
            } catch (MerchantDomainException exception) {
                MessageSource source = exception.getMessageSource();
                if (source instanceof MerchantDomainError.DuplicateDefaultStorefront) {
                    log.info("Default storefront already created concurrently for merchant {}", eventMerchantId);
                    return;
                }
                if (source instanceof MerchantDomainError.DuplicateSlug) {
                    log.info("Unique slug conflict for merchant {} on attempt {}; retrying",
                            eventMerchantId, attempt);
                    continue;
                }
                throw exception;
            }
        }
        throw new IllegalStateException("Exhausted slug collision retries for merchant " + eventMerchantId);
    }

    private String createFallbackSuffix(int attempt) {
        if (attempt <= StorefrontSlugGenerator.MAX_DETERMINISTIC_ATTEMPTS) {
            return null;
        }
        String raw = UUID.randomUUID().toString();
        String compact = raw.replace("-", "");
        String lowered = compact.toLowerCase(Locale.ROOT);
        return lowered.substring(0, 8);
    }
}
