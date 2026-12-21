package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.merchant.application.exception.MerchantServiceError;
import com.merchant.application.exception.MerchantServiceException;
import com.merchant.application.model.write.ChangeStorefrontLifecycleCommand;
import com.merchant.application.model.write.StorefrontResult;
import com.merchant.application.port.inbound.ChangeStorefrontLifecycleUseCase;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.aggregate.Storefront;
import com.merchant.domain.aggregate.StorefrontChannelBrand;
import com.merchant.domain.policy.StorefrontOwnershipPolicy;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import com.merchant.domain.port.outbound.StorefrontChannelBrandRepository;
import com.merchant.domain.port.outbound.StorefrontRepository;
import com.merchant.domain.service.StorefrontProvisioningService;
import com.merchant.domain.valueobject.LifecycleReason;
import lombok.RequiredArgsConstructor;

import java.time.Instant;

@RequiredArgsConstructor
public class ChangeStorefrontLifecycleService implements ChangeStorefrontLifecycleUseCase {

    private final MerchantAccountRepository merchants;
    private final StorefrontRepository storefronts;
    private final StorefrontChannelBrandRepository channelBrands;
    private final StorefrontProvisioningService provisioningService;
    private final StorefrontOwnershipPolicy ownershipPolicy;

    @Override
    public StorefrontResult execute(ChangeStorefrontLifecycleCommand command) {
        MerchantAccount merchant = merchants.findById(command.merchantId())
                .orElseThrow(() -> merchantNotFound(command.merchantId()));
        Storefront storefront = storefronts.findById(command.storefrontId())
                .orElseThrow(() -> new MerchantServiceException(
                        new MerchantServiceError.StorefrontNotFound(command.storefrontId().getValue()),
                        "Storefront not found"
                ));
        ownershipPolicy.requireOwned(storefront, command.merchantId());
        Instant now = Instant.now();

        switch (command.action()) {
            case ACTIVATE -> {
                provisioningService.requireOperational(merchant);
                storefront.activate(now);
            }
            case SUSPEND -> storefront.suspend(new LifecycleReason(command.reason()), now);
            case REACTIVATE -> {
                provisioningService.requireOperational(merchant);
                storefront.reactivate(now);
            }
            case CLOSE -> storefront.close(new LifecycleReason(command.reason()), now);
        }
        Storefront saved = storefronts.save(storefront);
        String salesChannelId = channelBrands.findByStorefrontId(saved.getId())
                .map(StorefrontChannelBrand::getSalesChannelId)
                .map(Id::getValue)
                .orElse(null);
        return StorefrontResult.from(saved, salesChannelId);
    }

    private MerchantServiceException merchantNotFound(Id merchantId) {
        return new MerchantServiceException(
                new MerchantServiceError.MerchantNotFound(merchantId.getValue()),
                "Merchant account not found"
        );
    }
}
