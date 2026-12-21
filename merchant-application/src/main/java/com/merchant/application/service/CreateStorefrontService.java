package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.merchant.application.exception.MerchantServiceError;
import com.merchant.application.exception.MerchantServiceException;
import com.merchant.application.model.write.CreateStorefrontCommand;
import com.merchant.application.model.write.StorefrontResult;
import com.merchant.application.port.inbound.CreateStorefrontUseCase;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.aggregate.Storefront;
import com.merchant.domain.policy.StorefrontSlugPolicy;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import com.merchant.domain.port.outbound.StorefrontRepository;
import com.merchant.domain.service.StorefrontProvisioningService;
import com.merchant.domain.valueobject.StorefrontName;
import com.merchant.domain.valueobject.StorefrontSlug;
import lombok.RequiredArgsConstructor;

import java.time.Instant;

@RequiredArgsConstructor
public class CreateStorefrontService implements CreateStorefrontUseCase {

    private final MerchantAccountRepository merchants;
    private final StorefrontRepository storefronts;
    private final StorefrontProvisioningService provisioningService;
    private final StorefrontSlugPolicy slugPolicy;
    private final IdGenerator ids;

    @Override
    public StorefrontResult execute(CreateStorefrontCommand command) {
        MerchantAccount merchant = merchants.findById(command.merchantId())
                .orElseThrow(() -> merchantNotFound(command.merchantId()));
        provisioningService.requireOperational(merchant);

        StorefrontSlug slug = new StorefrontSlug(command.slug());
        slugPolicy.requireNotReserved(slug);

        Instant now = Instant.now();
        slugPolicy.requireAvailable(
                slug,
                storefronts.existsSlug(slug, null),
                storefronts.existsActiveSlugCooldownForOtherStorefront(slug, null, now)
        );

        Storefront storefront = Storefront.createDraft(
                ids.generateId(),
                merchant.getId(),
                new StorefrontName(command.name()),
                slug,
                now
        );
        return StorefrontResult.from(storefronts.save(storefront), null);
    }

    private MerchantServiceException merchantNotFound(Id merchantId) {
        return new MerchantServiceException(
                new MerchantServiceError.MerchantNotFound(merchantId.getValue()),
                "Merchant account not found"
        );
    }
}
