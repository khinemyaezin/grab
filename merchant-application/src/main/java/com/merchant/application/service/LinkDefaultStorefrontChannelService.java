package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.merchant.application.model.write.LinkDefaultStorefrontChannelCommand;
import com.merchant.application.model.write.LinkDefaultStorefrontChannelResult;
import com.merchant.application.port.inbound.LinkDefaultStorefrontChannelUseCase;
import com.merchant.application.port.outbound.MerchantWebsiteChannelLookupPort;
import com.merchant.domain.aggregate.Storefront;
import com.merchant.domain.aggregate.StorefrontChannelBrand;
import com.merchant.domain.policy.StorefrontChannelBrandPolicy;
import com.merchant.domain.port.outbound.StorefrontChannelBrandRepository;
import com.merchant.domain.port.outbound.StorefrontRepository;
import lombok.RequiredArgsConstructor;

import java.util.Objects;
import java.util.Optional;

@RequiredArgsConstructor
public class LinkDefaultStorefrontChannelService implements LinkDefaultStorefrontChannelUseCase {
    private final StorefrontRepository storefronts;
    private final StorefrontChannelBrandRepository channelBrands;
    private final StorefrontChannelBrandPolicy brandPolicy;
    private final MerchantWebsiteChannelLookupPort websiteChannelLookup;
    private final IdGenerator idGenerator;

    @Override
    public LinkDefaultStorefrontChannelResult execute(LinkDefaultStorefrontChannelCommand command) {
        Id commandMerchantId = command.merchantId();
        Id merchantId = Objects.requireNonNull(commandMerchantId, "merchantId is required");
        Id commandStorefrontId = command.storefrontId();
        Id storefrontId = resolveStorefrontId(merchantId, commandStorefrontId);
        Id commandChannelId = command.salesChannelId();
        Id salesChannelId = resolveSalesChannelId(merchantId, commandChannelId);
        if (storefrontId == null || salesChannelId == null) {
            return LinkDefaultStorefrontChannelResult.asWaiting(storefrontId, salesChannelId);
        }

        Optional<StorefrontChannelBrand> existingOpt = channelBrands.findByStorefrontId(storefrontId);
        StorefrontChannelBrand existing = existingOpt.orElse(null);
        brandPolicy.requireAttachable(existing, salesChannelId);
        if (existing != null) {
            return LinkDefaultStorefrontChannelResult.asLinked(storefrontId, salesChannelId);
        }

        String compositeKey = StorefrontChannelBrand.compositeKey(storefrontId, salesChannelId);
        Id brandId = idGenerator.convertIdFrom(compositeKey);
        StorefrontChannelBrand attachment = StorefrontChannelBrand.attach(brandId, storefrontId, salesChannelId);
        channelBrands.save(attachment);
        return LinkDefaultStorefrontChannelResult.asLinked(storefrontId, salesChannelId);
    }

    private Id resolveStorefrontId(Id merchantId, Id suppliedStorefrontId) {
        if (suppliedStorefrontId != null) {
            return suppliedStorefrontId;
        }
        Optional<Storefront> defaultOpt = storefronts.findDefaultByMerchantId(merchantId);
        if (defaultOpt.isEmpty()) {
            return null;
        }
        Storefront defaultStorefront = defaultOpt.get();
        return defaultStorefront.getId();
    }

    private Id resolveSalesChannelId(Id merchantId, Id suppliedSalesChannelId) {
        if (suppliedSalesChannelId != null) {
            return suppliedSalesChannelId;
        }
        Optional<Id> websiteChannelOpt = websiteChannelLookup.findWebsiteChannelIdByMerchantId(merchantId);
        return websiteChannelOpt.orElse(null);
    }
}
