package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.merchant.application.model.write.ProvisionDefaultStorefrontCommand;
import com.merchant.application.model.write.ProvisionDefaultStorefrontResult;
import com.merchant.application.port.inbound.ProvisionDefaultStorefrontUseCase;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.aggregate.Storefront;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import com.merchant.domain.port.outbound.StorefrontRepository;
import com.merchant.domain.service.StorefrontProvisioningService;
import com.merchant.domain.service.StorefrontSlugGenerator;
import com.merchant.domain.valueobject.MerchantName;
import com.merchant.domain.valueobject.StorefrontName;
import com.merchant.domain.valueobject.StorefrontSlug;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

@RequiredArgsConstructor
public class ProvisionDefaultStorefrontService implements ProvisionDefaultStorefrontUseCase {
    private final MerchantAccountRepository merchants;
    private final StorefrontRepository storefronts;
    private final StorefrontProvisioningService provisioningService;
    private final StorefrontSlugGenerator slugGenerator;
    private final IdGenerator ids;

    @Override
    public ProvisionDefaultStorefrontResult execute(ProvisionDefaultStorefrontCommand command) {
        Id merchantId = Objects.requireNonNull(command.merchantId(), "merchantId is required");
        Optional<MerchantAccount> merchantOpt = merchants.findById(merchantId);
        if (merchantOpt.isEmpty()) {
            return ProvisionDefaultStorefrontResult.asSkipped();
        }
        MerchantAccount merchant = merchantOpt.get();
        boolean supported = provisioningService.supportsAutomaticProvisioning(merchant);
        if (!supported) {
            return ProvisionDefaultStorefrontResult.asSkipped();
        }

        Optional<Storefront> existingOpt = storefronts.findDefaultByMerchantId(merchantId);
        if (existingOpt.isPresent()) {
            Storefront existing = existingOpt.get();
            return ProvisionDefaultStorefrontResult.asExisting(existing.getId(), existing.getSlug().value());
        }

        MerchantName merchantName = merchant.getName();
        String displayName = merchantName.displayName();
        String baseSlug = slugGenerator.normalizeBase(displayName);
        int attempt = command.attempt();
        String fallbackSuffix = command.fallbackSuffix();
        StorefrontSlug candidateSlug = slugGenerator.candidateForAttempt(baseSlug, attempt, fallbackSuffix);

        Instant occurredAt = command.occurredAt();
        Instant now = occurredAt == null ? Instant.now() : occurredAt;

        boolean slugTaken = storefronts.existsSlug(candidateSlug, null)
                || storefronts.existsActiveSlugCooldownForOtherStorefront(candidateSlug, null, now);
        if (slugTaken) {
            return ProvisionDefaultStorefrontResult.asSlugCollision(candidateSlug.value());
        }

        Id storefrontId = ids.generateId();
        StorefrontName storefrontName = new StorefrontName(displayName);
        Storefront storefront = Storefront.createDefaultActive(
                storefrontId,
                merchantId,
                storefrontName,
                candidateSlug,
                now
        );
        Storefront saved = storefronts.save(storefront);
        Id savedId = saved.getId();
        String savedSlug = saved.getSlug().value();
        return ProvisionDefaultStorefrontResult.asCreated(savedId, savedSlug);
    }
}
