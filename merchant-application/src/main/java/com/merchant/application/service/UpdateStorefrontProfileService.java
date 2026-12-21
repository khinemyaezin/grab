package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.merchant.application.exception.MerchantServiceError;
import com.merchant.application.exception.MerchantServiceException;
import com.merchant.application.model.write.StorefrontResult;
import com.merchant.application.model.write.UpdateStorefrontProfileCommand;
import com.merchant.application.port.inbound.UpdateStorefrontProfileUseCase;
import com.merchant.application.port.outbound.StorefrontMediaStoragePort;
import com.merchant.domain.aggregate.Storefront;
import com.merchant.domain.aggregate.StorefrontChannelBrand;
import com.merchant.domain.policy.StorefrontMediaPolicy;
import com.merchant.domain.policy.StorefrontOwnershipPolicy;
import com.merchant.domain.policy.StorefrontSlugPolicy;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import com.merchant.domain.port.outbound.StorefrontChannelBrandRepository;
import com.merchant.domain.port.outbound.StorefrontRepository;
import com.merchant.domain.valueobject.StorefrontBio;
import com.merchant.domain.valueobject.StorefrontBranding;
import com.merchant.domain.valueobject.StorefrontMediaAsset;
import com.merchant.domain.valueobject.StorefrontMediaKey;
import com.merchant.domain.valueobject.StorefrontMediaType;
import com.merchant.domain.valueobject.StorefrontName;
import com.merchant.domain.valueobject.StorefrontSlug;
import lombok.RequiredArgsConstructor;

import java.time.Instant;

@RequiredArgsConstructor
public class UpdateStorefrontProfileService implements UpdateStorefrontProfileUseCase {

    private final MerchantAccountRepository merchants;
    private final StorefrontRepository storefronts;
    private final StorefrontChannelBrandRepository channelBrands;
    private final StorefrontMediaStoragePort mediaStorage;
    private final StorefrontOwnershipPolicy ownershipPolicy;
    private final StorefrontSlugPolicy slugPolicy;
    private final StorefrontMediaPolicy mediaPolicy;

    @Override
    public StorefrontResult execute(UpdateStorefrontProfileCommand command) {
        Id merchantId = command.merchantId();
        if (merchants.findById(merchantId).isEmpty()) {
            throw merchantNotFound(merchantId);
        }
        Storefront storefront = requireStorefront(command.storefrontId());
        ownershipPolicy.requireOwned(storefront, merchantId);
        storefront.requireEditable();

        StorefrontSlug slug = resolveSlug(command.slug(), storefront);
        slugPolicy.requireNotReserved(slug);

        Instant now = Instant.now();
        slugPolicy.requireAvailable(
                slug,
                storefronts.existsSlug(slug, storefront.getId()),
                storefronts.existsActiveSlugCooldownForOtherStorefront(slug, storefront.getId(), now)
        );

        StorefrontBranding previousBranding = storefront.getBranding();
        StorefrontMediaAsset resolvedLogo = resolveMediaAsset(
                command.logoStorageKey(),
                previousBranding.logo(),
                merchantId,
                storefront.getId(),
                StorefrontMediaType.LOGO
        );
        StorefrontMediaAsset resolvedBanner = resolveMediaAsset(
                command.bannerStorageKey(),
                previousBranding.banner(),
                merchantId,
                storefront.getId(),
                StorefrontMediaType.BANNER
        );
        StorefrontBranding nextBranding = new StorefrontBranding(
                StorefrontBio.ofNullable(command.bio()),
                resolvedLogo,
                resolvedBanner
        );

        storefront.updateBranding(new StorefrontName(command.name()), slug, nextBranding, now);
        Storefront saved = storefronts.save(storefront);

        deleteReplacedMedia(previousBranding.logo(), resolvedLogo);
        deleteReplacedMedia(previousBranding.banner(), resolvedBanner);

        return StorefrontResult.from(saved, resolveSalesChannelId(saved.getId()));
    }

    private StorefrontSlug resolveSlug(String requestedSlug, Storefront storefront) {
        return requestedSlug == null || requestedSlug.isBlank()
                ? storefront.getSlug()
                : new StorefrontSlug(requestedSlug);
    }

    private StorefrontMediaAsset resolveMediaAsset(
            String requestedKey,
            StorefrontMediaAsset currentAsset,
            Id merchantId,
            Id storefrontId,
            StorefrontMediaType mediaType
    ) {
        if (requestedKey == null || requestedKey.isBlank()) {
            return null;
        }
        StorefrontMediaKey candidateKey = new StorefrontMediaKey(requestedKey);
        if (currentAsset != null && currentAsset.storageKey().equals(candidateKey)) {
            return currentAsset;
        }
        mediaPolicy.requireOwnedMediaKey(candidateKey, merchantId, storefrontId, mediaType);
        mediaPolicy.requireObjectUploaded(candidateKey, mediaStorage.objectExists(candidateKey));
        return new StorefrontMediaAsset(candidateKey, mediaStorage.resolvePublicUrl(candidateKey));
    }

    private void deleteReplacedMedia(StorefrontMediaAsset previousAsset, StorefrontMediaAsset nextAsset) {
        if (previousAsset == null) {
            return;
        }
        if (nextAsset != null && previousAsset.storageKey().equals(nextAsset.storageKey())) {
            return;
        }
        mediaStorage.deleteBestEffort(previousAsset.storageKey());
    }

    private Storefront requireStorefront(Id storefrontId) {
        return storefronts.findById(storefrontId).orElseThrow(() -> new MerchantServiceException(
                new MerchantServiceError.StorefrontNotFound(storefrontId.getValue()),
                "Storefront not found"
        ));
    }

    private String resolveSalesChannelId(Id storefrontId) {
        return channelBrands.findByStorefrontId(storefrontId)
                .map(StorefrontChannelBrand::getSalesChannelId)
                .map(Id::getValue)
                .orElse(null);
    }

    private MerchantServiceException merchantNotFound(Id merchantId) {
        return new MerchantServiceException(
                new MerchantServiceError.MerchantNotFound(merchantId.getValue()),
                "Merchant account not found"
        );
    }
}
