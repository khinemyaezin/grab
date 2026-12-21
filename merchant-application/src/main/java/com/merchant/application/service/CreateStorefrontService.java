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
import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import com.merchant.domain.port.outbound.StorefrontRepository;
import com.merchant.domain.service.StorefrontProvisioningService;
import com.merchant.domain.valueobject.StorefrontName;
import com.merchant.domain.valueobject.StorefrontSlug;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.Optional;

@RequiredArgsConstructor
public class CreateStorefrontService implements CreateStorefrontUseCase {

    private final MerchantAccountRepository merchants;
    private final StorefrontRepository storefronts;
    private final StorefrontProvisioningService provisioningService;
    private final IdGenerator ids;

    @Override
    public StorefrontResult execute(CreateStorefrontCommand command) {
        Id merchantId = command.merchantId();
        Optional<MerchantAccount> merchantOpt = merchants.findById(merchantId);
        if (merchantOpt.isEmpty()) {
            throw notFound(merchantId);
        }
        MerchantAccount merchant = merchantOpt.get();
        provisioningService.requireOperational(merchant);

        StorefrontSlug slug = new StorefrontSlug(command.slug());
        boolean exists = storefronts.existsSlug(slug, null);
        if (exists) {
            MerchantDomainError.DuplicateSlug error = new MerchantDomainError.DuplicateSlug(slug.value());
            throw new MerchantDomainException(error, "Storefront slug is already used");
        }

        Id storefrontId = ids.generateId();
        StorefrontName storefrontName = new StorefrontName(command.name());
        Instant now = Instant.now();
        Storefront storefront = Storefront.createDraft(storefrontId, merchant.getId(), storefrontName, slug, now);
        Storefront saved = storefronts.save(storefront);
        return StorefrontResult.from(saved);
    }

    private MerchantServiceException notFound(Id merchantId) {
        MerchantServiceError.MerchantNotFound error = new MerchantServiceError.MerchantNotFound(merchantId.getValue());
        return new MerchantServiceException(error, "Merchant account not found");
    }
}
