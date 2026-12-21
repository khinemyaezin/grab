package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.impl.CommonId;
import com.merchant.application.exception.MerchantServiceException;
import com.merchant.application.model.write.StorefrontResult;
import com.merchant.application.model.write.UpdateStorefrontProfileCommand;
import com.merchant.application.port.outbound.StorefrontMediaStoragePort;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.aggregate.Storefront;
import com.merchant.domain.aggregate.StorefrontChannelBrand;
import com.merchant.domain.enums.MerchantStatus;
import com.merchant.domain.enums.MerchantType;
import com.merchant.domain.enums.StorefrontStatus;
import com.merchant.domain.event.StorefrontBrandingUpdatedEvent;
import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.policy.StorefrontMediaPolicy;
import com.merchant.domain.policy.StorefrontOwnershipPolicy;
import com.merchant.domain.policy.StorefrontSlugPolicy;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import com.merchant.domain.port.outbound.StorefrontChannelBrandRepository;
import com.merchant.domain.port.outbound.StorefrontRepository;
import com.merchant.domain.valueobject.LifecycleReason;
import com.merchant.domain.valueobject.MerchantName;
import com.merchant.domain.valueobject.StorefrontBio;
import com.merchant.domain.valueobject.StorefrontBranding;
import com.merchant.domain.valueobject.StorefrontMediaAsset;
import com.merchant.domain.valueobject.StorefrontMediaKey;
import com.merchant.domain.valueobject.StorefrontMediaType;
import com.merchant.domain.valueobject.StorefrontName;
import com.merchant.domain.valueobject.StorefrontSlug;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UpdateStorefrontProfileServiceTest {
    private static final Instant NOW = Instant.parse("2026-09-17T00:00:00Z");

    @Mock
    private MerchantAccountRepository merchants;
    @Mock
    private StorefrontRepository storefronts;
    @Mock
    private StorefrontChannelBrandRepository channelBrands;
    @Mock
    private StorefrontMediaStoragePort mediaStorage;

    private UpdateStorefrontProfileService service;

    private final Id merchantId = new CommonId("merchant-1");
    private final Id storefrontId = new CommonId("sf-1");
    private final Id channelId = new CommonId("ch-1");

    @BeforeEach
    void setUp() {
        service = new UpdateStorefrontProfileService(
                merchants,
                storefronts,
                channelBrands,
                mediaStorage,
                new StorefrontOwnershipPolicy(),
                new StorefrontSlugPolicy(),
                new StorefrontMediaPolicy()
        );
    }

    @Test
    void execute_withUnchangedSlugAndNewLogo_shouldSaveAndReturnChannelId() {
        MerchantAccount merchant = activeMerchant();
        StorefrontMediaKey oldLogoKey = StorefrontMediaKey.forAsset(
                merchantId, storefrontId, StorefrontMediaType.LOGO, new CommonId("old-logo"), ".png");
        StorefrontMediaKey newLogoKey = StorefrontMediaKey.forAsset(
                merchantId, storefrontId, StorefrontMediaType.LOGO, new CommonId("new-logo"), ".png");
        StorefrontBranding currentBranding = new StorefrontBranding(
                null,
                new StorefrontMediaAsset(oldLogoKey, "https://cdn.example.com/old.png"),
                null
        );
        Storefront storefront = new Storefront(
                storefrontId,
                merchantId,
                new StorefrontName("Urban Wear"),
                new StorefrontSlug("urban-wear"),
                currentBranding,
                StorefrontStatus.ACTIVE,
                true,
                null,
                List.of(),
                NOW,
                NOW,
                1
        );
        when(merchants.findById(merchantId)).thenReturn(Optional.of(merchant));
        when(storefronts.findById(storefrontId)).thenReturn(Optional.of(storefront));
        when(storefronts.existsSlug(new StorefrontSlug("urban-wear"), storefrontId)).thenReturn(false);
        when(storefronts.existsActiveSlugCooldownForOtherStorefront(eq(new StorefrontSlug("urban-wear")), eq(storefrontId), any())).thenReturn(false);
        when(mediaStorage.objectExists(newLogoKey)).thenReturn(true);
        when(mediaStorage.resolvePublicUrl(newLogoKey)).thenReturn("https://cdn.example.com/new.png");
        when(storefronts.save(storefront)).thenReturn(storefront);
        when(channelBrands.findByStorefrontId(storefrontId))
                .thenReturn(Optional.of(new StorefrontChannelBrand(new CommonId("brand-1"), storefrontId, channelId)));

        UpdateStorefrontProfileCommand command = new UpdateStorefrontProfileCommand(
                storefrontId,
                merchantId,
                "Urban Wear Studio",
                "urban-wear",
                "Streetwear essentials",
                newLogoKey.value(),
                null
        );

        StorefrontResult result = service.execute(command);

        assertThat(result.name()).isEqualTo("Urban Wear Studio");
        assertThat(result.slug()).isEqualTo("urban-wear");
        assertThat(result.bio()).isEqualTo("Streetwear essentials");
        assertThat(result.logoUrl()).isEqualTo("https://cdn.example.com/new.png");
        assertThat(result.salesChannelId()).isEqualTo("ch-1");
        StorefrontBrandingUpdatedEvent emitted = (StorefrontBrandingUpdatedEvent) storefront.getEvents().getLast();
        assertThat(emitted.replacedMediaKeys()).containsExactly(oldLogoKey);
        verify(mediaStorage, never()).delete(any());
    }

    @Test
    void execute_withOmittedFields_shouldPreserveExistingNameBioAndMedia() {
        MerchantAccount merchant = activeMerchant();
        StorefrontMediaKey existingLogoKey = StorefrontMediaKey.forAsset(
                merchantId, storefrontId, StorefrontMediaType.LOGO, new CommonId("logo-1"), ".png");
        StorefrontMediaKey existingBannerKey = StorefrontMediaKey.forAsset(
                merchantId, storefrontId, StorefrontMediaType.BANNER, new CommonId("banner-1"), ".webp");
        StorefrontBranding currentBranding = new StorefrontBranding(
                new StorefrontBio("Original bio"),
                new StorefrontMediaAsset(existingLogoKey, "https://cdn.example.com/logo.png"),
                new StorefrontMediaAsset(existingBannerKey, "https://cdn.example.com/banner.webp")
        );
        Storefront storefront = new Storefront(
                storefrontId,
                merchantId,
                new StorefrontName("Urban Wear"),
                new StorefrontSlug("urban-wear"),
                currentBranding,
                StorefrontStatus.ACTIVE,
                true,
                null,
                List.of(),
                NOW,
                NOW,
                1
        );
        when(merchants.findById(merchantId)).thenReturn(Optional.of(merchant));
        when(storefronts.findById(storefrontId)).thenReturn(Optional.of(storefront));
        when(storefronts.existsSlug(new StorefrontSlug("urban-wear"), storefrontId)).thenReturn(false);
        when(storefronts.existsActiveSlugCooldownForOtherStorefront(eq(new StorefrontSlug("urban-wear")), eq(storefrontId), any()))
                .thenReturn(false);
        when(storefronts.save(storefront)).thenReturn(storefront);
        when(channelBrands.findByStorefrontId(storefrontId)).thenReturn(Optional.empty());

        UpdateStorefrontProfileCommand command = new UpdateStorefrontProfileCommand(
                storefrontId, merchantId, null, null, null, null, null
        );

        StorefrontResult result = service.execute(command);

        assertThat(result.name()).isEqualTo("Urban Wear");
        assertThat(result.bio()).isEqualTo("Original bio");
        assertThat(result.logoStorageKey()).isEqualTo(existingLogoKey.value());
        assertThat(result.bannerStorageKey()).isEqualTo(existingBannerKey.value());
        StorefrontBrandingUpdatedEvent emitted = (StorefrontBrandingUpdatedEvent) storefront.getEvents().getLast();
        assertThat(emitted.replacedMediaKeys()).isEmpty();
        verify(mediaStorage, never()).delete(any());
    }

    @Test
    void execute_withBlankMediaKeysAndBio_shouldClearAndDeleteReplacedMedia() {
        MerchantAccount merchant = activeMerchant();
        StorefrontMediaKey existingLogoKey = StorefrontMediaKey.forAsset(
                merchantId, storefrontId, StorefrontMediaType.LOGO, new CommonId("logo-1"), ".png");
        StorefrontBranding currentBranding = new StorefrontBranding(
                new StorefrontBio("Original bio"),
                new StorefrontMediaAsset(existingLogoKey, "https://cdn.example.com/logo.png"),
                null
        );
        Storefront storefront = new Storefront(
                storefrontId,
                merchantId,
                new StorefrontName("Urban Wear"),
                new StorefrontSlug("urban-wear"),
                currentBranding,
                StorefrontStatus.ACTIVE,
                true,
                null,
                List.of(),
                NOW,
                NOW,
                1
        );
        when(merchants.findById(merchantId)).thenReturn(Optional.of(merchant));
        when(storefronts.findById(storefrontId)).thenReturn(Optional.of(storefront));
        when(storefronts.existsSlug(new StorefrontSlug("urban-wear"), storefrontId)).thenReturn(false);
        when(storefronts.existsActiveSlugCooldownForOtherStorefront(eq(new StorefrontSlug("urban-wear")), eq(storefrontId), any()))
                .thenReturn(false);
        when(storefronts.save(storefront)).thenReturn(storefront);
        when(channelBrands.findByStorefrontId(storefrontId)).thenReturn(Optional.empty());

        UpdateStorefrontProfileCommand command = new UpdateStorefrontProfileCommand(
                storefrontId, merchantId, "Urban Wear", "urban-wear", "", "", null
        );

        StorefrontResult result = service.execute(command);

        assertThat(result.bio()).isNull();
        assertThat(result.logoStorageKey()).isNull();
        StorefrontBrandingUpdatedEvent emitted = (StorefrontBrandingUpdatedEvent) storefront.getEvents().getLast();
        assertThat(emitted.replacedMediaKeys()).containsExactly(existingLogoKey);
        verify(mediaStorage, never()).delete(any());
    }

    @Test
    void execute_withReservedSlug_shouldReject() {
        when(merchants.findById(merchantId)).thenReturn(Optional.of(activeMerchant()));
        when(storefronts.findById(storefrontId)).thenReturn(Optional.of(activeStorefront()));

        UpdateStorefrontProfileCommand command = new UpdateStorefrontProfileCommand(
                storefrontId, merchantId, "Admin", "admin", null, null, null
        );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(MerchantDomainException.class)
                .extracting(ex -> ((MerchantDomainException) ex).getMessageSource())
                .isInstanceOf(MerchantDomainError.ReservedSlug.class);
    }

    @Test
    void execute_withSlugInOtherCooldown_shouldReject() {
        StorefrontSlug takenSlug = new StorefrontSlug("taken-cool");
        when(merchants.findById(merchantId)).thenReturn(Optional.of(activeMerchant()));
        when(storefronts.findById(storefrontId)).thenReturn(Optional.of(activeStorefront()));
        when(storefronts.existsSlug(takenSlug, storefrontId)).thenReturn(false);
        when(storefronts.existsActiveSlugCooldownForOtherStorefront(eq(takenSlug), eq(storefrontId), any())).thenReturn(true);

        UpdateStorefrontProfileCommand command = new UpdateStorefrontProfileCommand(
                storefrontId, merchantId, "Taken", "taken-cool", null, null, null
        );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(MerchantDomainException.class)
                .extracting(ex -> ((MerchantDomainException) ex).getMessageSource())
                .isInstanceOf(MerchantDomainError.SlugInCooldown.class);
    }

    @Test
    void execute_onClosedStorefront_shouldReject() {
        Storefront closed = new Storefront(
                storefrontId,
                merchantId,
                new StorefrontName("Closed Shop"),
                new StorefrontSlug("closed-shop"),
                StorefrontBranding.empty(),
                StorefrontStatus.CLOSED,
                true,
                new LifecycleReason("Shut down"),
                List.of(),
                NOW,
                NOW,
                2
        );
        when(merchants.findById(merchantId)).thenReturn(Optional.of(activeMerchant()));
        when(storefronts.findById(storefrontId)).thenReturn(Optional.of(closed));

        UpdateStorefrontProfileCommand command = new UpdateStorefrontProfileCommand(
                storefrontId, merchantId, "Reopen", "closed-shop", null, null, null
        );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(MerchantDomainException.class)
                .extracting(ex -> ((MerchantDomainException) ex).getMessageSource())
                .isInstanceOf(MerchantDomainError.InvalidStorefrontTransition.class);
    }

    @Test
    void execute_withForeignMerchant_shouldReject() {
        when(merchants.findById(new CommonId("merchant-2"))).thenReturn(Optional.of(merchant("merchant-2", MerchantStatus.ACTIVE)));
        when(storefronts.findById(storefrontId)).thenReturn(Optional.of(activeStorefront()));

        UpdateStorefrontProfileCommand command = new UpdateStorefrontProfileCommand(
                storefrontId, new CommonId("merchant-2"), "Hijack", "hijack", null, null, null
        );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(MerchantDomainException.class)
                .extracting(ex -> ((MerchantDomainException) ex).getMessageSource())
                .isInstanceOf(MerchantDomainError.StorefrontNotOwned.class);
    }

    @Test
    void execute_withMissingMerchant_shouldThrowNotFound() {
        when(merchants.findById(merchantId)).thenReturn(Optional.empty());

        UpdateStorefrontProfileCommand command = new UpdateStorefrontProfileCommand(
                storefrontId, merchantId, "Shop", "shop", null, null, null
        );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(MerchantServiceException.class);
    }

    private MerchantAccount activeMerchant() {
        return merchant("merchant-1", MerchantStatus.ACTIVE);
    }

    private MerchantAccount merchant(String id, MerchantStatus status) {
        return new MerchantAccount(
                new CommonId(id),
                new CommonId("user-1"),
                MerchantType.THIRD_PARTY,
                "US",
                new MerchantName("Urban Wear", "Urban Wear LLC"),
                null,
                null,
                null,
                status,
                null,
                null,
                null,
                NOW,
                NOW,
                1
        );
    }

    private Storefront activeStorefront() {
        return new Storefront(
                storefrontId,
                merchantId,
                new StorefrontName("Urban Wear"),
                new StorefrontSlug("urban-wear"),
                StorefrontBranding.empty(),
                StorefrontStatus.ACTIVE,
                true,
                null,
                List.of(),
                NOW,
                NOW,
                1
        );
    }
}
