package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.id.impl.CommonId;
import com.merchant.application.model.write.LinkDefaultStorefrontChannelCommand;
import com.merchant.application.model.write.LinkDefaultStorefrontChannelResult;
import com.merchant.application.port.outbound.MerchantWebsiteChannelLookupPort;
import com.merchant.domain.aggregate.Storefront;
import com.merchant.domain.aggregate.StorefrontChannelBrand;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.policy.StorefrontChannelBrandPolicy;
import com.merchant.domain.port.outbound.StorefrontChannelBrandRepository;
import com.merchant.domain.port.outbound.StorefrontRepository;
import com.merchant.domain.valueobject.StorefrontName;
import com.merchant.domain.valueobject.StorefrontSlug;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LinkDefaultStorefrontChannelServiceTest {
    private final Instant now = Instant.parse("2026-12-21T00:00:00Z");
    private final StorefrontRepository storefronts = mock(StorefrontRepository.class);
    private final StorefrontChannelBrandRepository channelBrands = mock(StorefrontChannelBrandRepository.class);
    private final StorefrontChannelBrandPolicy brandPolicy = new StorefrontChannelBrandPolicy();
    private final MerchantWebsiteChannelLookupPort lookupPort = mock(MerchantWebsiteChannelLookupPort.class);
    private final IdGenerator idGenerator = new IdGenerator() {
        @Override
        public Id generateId() {
            return new CommonId("generated");
        }

        @Override
        public Id convertIdFrom(String value) {
            return new CommonId(value);
        }
    };
    private final LinkDefaultStorefrontChannelService service = new LinkDefaultStorefrontChannelService(
            storefronts, channelBrands, brandPolicy, lookupPort, idGenerator);

    @Test
    void execute_storefrontFirst_waitsWhenWebsiteChannelMissing() {
        Id merchantId = new CommonId("mer-1");
        Id storefrontId = new CommonId("sf-1");
        when(lookupPort.findWebsiteChannelIdByMerchantId(merchantId)).thenReturn(Optional.empty());

        LinkDefaultStorefrontChannelCommand command =
                new LinkDefaultStorefrontChannelCommand(merchantId, storefrontId, null);
        LinkDefaultStorefrontChannelResult result = service.execute(command);

        assertThat(result.waitingForCounterpart()).isTrue();
        assertThat(result.linked()).isFalse();
        verify(channelBrands, never()).save(any());
    }

    @Test
    void execute_storefrontFirst_linksWhenWebsiteChannelExists() {
        Id merchantId = new CommonId("mer-1");
        Id storefrontId = new CommonId("sf-1");
        Id channelId = new CommonId("ch-1");
        when(lookupPort.findWebsiteChannelIdByMerchantId(merchantId)).thenReturn(Optional.of(channelId));
        when(channelBrands.findByStorefrontId(storefrontId)).thenReturn(Optional.empty());

        LinkDefaultStorefrontChannelCommand command =
                new LinkDefaultStorefrontChannelCommand(merchantId, storefrontId, null);
        LinkDefaultStorefrontChannelResult result = service.execute(command);

        assertThat(result.linked()).isTrue();
        assertThat(result.waitingForCounterpart()).isFalse();
        verify(channelBrands).save(argThat(brand ->
                brand.getStorefrontId().equals(storefrontId) && brand.getSalesChannelId().equals(channelId)));
    }

    @Test
    void execute_channelFirst_linksDefaultStorefrontWhenPresent() {
        Id merchantId = new CommonId("mer-1");
        Id storefrontId = new CommonId("sf-1");
        Id channelId = new CommonId("ch-1");
        Storefront defaultStorefront = Storefront.createDefaultActive(
                storefrontId,
                merchantId,
                new StorefrontName("Urban Wear"),
                new StorefrontSlug("urban-wear"),
                now
        );
        when(storefronts.findDefaultByMerchantId(merchantId)).thenReturn(Optional.of(defaultStorefront));
        when(channelBrands.findByStorefrontId(storefrontId)).thenReturn(Optional.empty());

        LinkDefaultStorefrontChannelCommand command =
                new LinkDefaultStorefrontChannelCommand(merchantId, null, channelId);
        LinkDefaultStorefrontChannelResult result = service.execute(command);

        assertThat(result.linked()).isTrue();
        verify(channelBrands).save(argThat(brand ->
                brand.getStorefrontId().equals(storefrontId) && brand.getSalesChannelId().equals(channelId)));
    }

    @Test
    void execute_sameChannelAlreadyLinked_isIdempotentNoOp() {
        Id merchantId = new CommonId("mer-1");
        Id storefrontId = new CommonId("sf-1");
        Id channelId = new CommonId("ch-1");
        StorefrontChannelBrand existing = StorefrontChannelBrand.attach(
                new CommonId("sf-1:ch-1"), storefrontId, channelId);
        when(channelBrands.findByStorefrontId(storefrontId)).thenReturn(Optional.of(existing));

        LinkDefaultStorefrontChannelCommand command =
                new LinkDefaultStorefrontChannelCommand(merchantId, storefrontId, channelId);
        LinkDefaultStorefrontChannelResult result = service.execute(command);

        assertThat(result.linked()).isTrue();
        verify(channelBrands, never()).save(any());
    }

    @Test
    void execute_differentChannelAlreadyLinked_rejectsConflict() {
        Id merchantId = new CommonId("mer-1");
        Id storefrontId = new CommonId("sf-1");
        Id existingChannelId = new CommonId("ch-1");
        Id otherChannelId = new CommonId("ch-2");
        StorefrontChannelBrand existing = StorefrontChannelBrand.attach(
                new CommonId("sf-1:ch-1"), storefrontId, existingChannelId);
        when(channelBrands.findByStorefrontId(storefrontId)).thenReturn(Optional.of(existing));

        LinkDefaultStorefrontChannelCommand command =
                new LinkDefaultStorefrontChannelCommand(merchantId, storefrontId, otherChannelId);

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(MerchantDomainException.class);
        verify(channelBrands, never()).save(any());
    }
}
