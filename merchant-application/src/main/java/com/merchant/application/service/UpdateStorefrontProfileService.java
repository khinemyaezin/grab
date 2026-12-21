package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.merchant.application.exception.MerchantServiceError;
import com.merchant.application.exception.MerchantServiceException;
import com.merchant.application.model.write.StorefrontResult;
import com.merchant.application.model.write.UpdateStorefrontProfileCommand;
import com.merchant.application.port.inbound.UpdateStorefrontProfileUseCase;
import com.merchant.application.util.StorefrontOwnership;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.aggregate.Storefront;
import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import com.merchant.domain.port.outbound.StorefrontRepository;
import com.merchant.domain.valueobject.StorefrontName;
import com.merchant.domain.valueobject.StorefrontSlug;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.Optional;

@RequiredArgsConstructor
public class UpdateStorefrontProfileService implements UpdateStorefrontProfileUseCase {

    private final MerchantAccountRepository merchants;
    private final StorefrontRepository storefronts;

    @Override
    public StorefrontResult execute(UpdateStorefrontProfileCommand command) {
        Id merchantId = command.merchantId();
        Optional<MerchantAccount> merchantOpt = merchants.findById(merchantId);
        if (merchantOpt.isEmpty()) {
            throw merchantNotFound(merchantId);
        }
        Id storefrontId = command.storefrontId();
        Storefront storefront = StorefrontOwnership.requireOwned(storefronts, storefrontId, merchantId);

        StorefrontName name = new StorefrontName(command.name());
        String requestedSlug = command.slug();
        StorefrontSlug slug = requestedSlug == null || requestedSlug.isBlank()
                ? storefront.getSlug()
                : new StorefrontSlug(requestedSlug);
        boolean exists = storefronts.existsSlug(slug, storefront.getId());
        if (exists) {
            MerchantDomainError.DuplicateSlug error = new MerchantDomainError.DuplicateSlug(slug.value());
            throw new MerchantDomainException(error, "Storefront slug is already used");
        }
        Instant now = Instant.now();
        storefront.rename(name, slug, now);
        Storefront saved = storefronts.save(storefront);
        return StorefrontResult.from(saved);
    }

    private MerchantServiceException merchantNotFound(Id merchantId) {
        MerchantServiceError.MerchantNotFound error = new MerchantServiceError.MerchantNotFound(merchantId.getValue());
        return new MerchantServiceException(error, "Merchant account not found");
    }
}
