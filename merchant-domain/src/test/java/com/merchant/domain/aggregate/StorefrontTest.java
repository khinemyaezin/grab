package com.merchant.domain.aggregate;

import com.grab.framework.id.impl.CommonId;
import com.merchant.domain.enums.StorefrontStatus;
import com.merchant.domain.event.StorefrontBrandingUpdatedEvent;
import com.merchant.domain.event.StorefrontCreatedEvent;
import com.merchant.domain.event.StorefrontStatusChangedEvent;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.policy.StorefrontSlugPolicy;
import com.merchant.domain.valueobject.LifecycleReason;
import com.merchant.domain.valueobject.StorefrontBio;
import com.merchant.domain.valueobject.StorefrontBranding;
import com.merchant.domain.valueobject.StorefrontMediaAsset;
import com.merchant.domain.valueobject.StorefrontMediaKey;
import com.merchant.domain.valueobject.StorefrontMediaType;
import com.merchant.domain.valueobject.StorefrontName;
import com.merchant.domain.valueobject.StorefrontSlug;
import com.merchant.domain.valueobject.StorefrontSlugCooldown;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StorefrontTest {
    private final Instant now = Instant.parse("2026-09-17T00:00:00Z");

    @Test
    void createDraft_shouldStartInDraftWithEmptyBrandingAndEmitCreatedEvent() {
        Storefront storefront = draft();

        assertThat(storefront.getStatus()).isEqualTo(StorefrontStatus.DRAFT);
        assertThat(storefront.isDefaultStorefront()).isFalse();
        assertThat(storefront.getBranding()).isEqualTo(StorefrontBranding.empty());
        assertThat(storefront.getSlugCooldowns()).isEmpty();
        assertThat(storefront.getEvents().getFirst()).isInstanceOf(StorefrontCreatedEvent.class);
    }

    @Test
    void createDefaultActive_shouldStartActiveAsDefaultAndEmitActiveCreatedEvent() {
        Storefront storefront = Storefront.createDefaultActive(
                new CommonId("storefront-default"),
                new CommonId("merchant-1"),
                new StorefrontName("Urban Wear"),
                new StorefrontSlug("urban-wear"),
                now
        );

        assertThat(storefront.getStatus()).isEqualTo(StorefrontStatus.ACTIVE);
        assertThat(storefront.isDefaultStorefront()).isTrue();
        StorefrontCreatedEvent event = (StorefrontCreatedEvent) storefront.getEvents().getFirst();
        assertThat(event.status()).isEqualTo("ACTIVE");
        assertThat(event.slug()).isEqualTo("urban-wear");
    }

    @Test
    void activate_fromDraft_shouldBecomeActive() {
        Storefront storefront = draft();

        storefront.activate(now.plusSeconds(10));

        assertThat(storefront.getStatus()).isEqualTo(StorefrontStatus.ACTIVE);
        assertThat(storefront.getEvents().getLast()).isInstanceOf(StorefrontStatusChangedEvent.class);
    }

    @Test
    void activate_fromSuspended_shouldRejectTransition() {
        Storefront storefront = draft();
        storefront.activate(now);
        storefront.suspend(new LifecycleReason("Maintenance"), now);

        assertThatThrownBy(() -> storefront.activate(now))
                .isInstanceOf(MerchantDomainException.class);
    }

    @Test
    void close_fromDraft_shouldBeRejected() {
        Storefront storefront = draft();

        assertThatThrownBy(() -> storefront.close(new LifecycleReason("Not launched"), now))
                .isInstanceOf(MerchantDomainException.class);
    }

    @Test
    void closed_isTerminalAndImmutable() {
        Storefront storefront = draft();
        storefront.activate(now);
        storefront.close(new LifecycleReason("No longer needed"), now);

        assertThat(storefront.getStatus()).isEqualTo(StorefrontStatus.CLOSED);
        assertThatThrownBy(() -> storefront.activate(now))
                .isInstanceOf(MerchantDomainException.class);
        assertThatThrownBy(() -> storefront.reactivate(now))
                .isInstanceOf(MerchantDomainException.class);
        assertThatThrownBy(() -> storefront.suspend(new LifecycleReason("Pause"), now))
                .isInstanceOf(MerchantDomainException.class);
        assertThatThrownBy(() -> storefront.updateBranding(
                new StorefrontName("Other"),
                new StorefrontSlug("other-shop"),
                StorefrontBranding.empty(),
                now
        )).isInstanceOf(MerchantDomainException.class);
    }

    @Test
    void suspendThenReactivateThenClose_shouldFollowLifecycle() {
        Storefront storefront = draft();
        storefront.activate(now);
        storefront.suspend(new LifecycleReason("Policy review"), now);
        storefront.reactivate(now);
        storefront.close(new LifecycleReason("Requested closure"), now);

        assertThat(storefront.getStatus()).isEqualTo(StorefrontStatus.CLOSED);
        assertThatThrownBy(() -> storefront.reactivate(now))
                .isInstanceOf(MerchantDomainException.class);
    }

    @Test
    void close_fromSuspended_shouldBeAllowed() {
        Storefront storefront = draft();
        storefront.activate(now);
        storefront.suspend(new LifecycleReason("Temporary pause"), now);

        storefront.close(new LifecycleReason("Permanent shutdown"), now.plusSeconds(60));

        assertThat(storefront.getStatus()).isEqualTo(StorefrontStatus.CLOSED);
    }

    @Test
    void updateBranding_withSameSlug_shouldUpdateBrandingWithoutAddingCooldown() {
        Storefront storefront = draft();
        storefront.activate(now);
        StorefrontMediaKey logoKey = StorefrontMediaKey.forAsset(
                new CommonId("merchant-1"),
                new CommonId("storefront-1"),
                StorefrontMediaType.LOGO,
                new CommonId("logo-1"),
                ".png"
        );
        StorefrontBranding branding = new StorefrontBranding(
                new StorefrontBio("Quality streetwear"),
                new StorefrontMediaAsset(logoKey, "https://cdn.example.com/logo.png"),
                null
        );

        storefront.updateBranding(new StorefrontName("Main Shop Updated"), new StorefrontSlug("main-shop"), branding, now);

        assertThat(storefront.getName().value()).isEqualTo("Main Shop Updated");
        assertThat(storefront.getBranding()).isEqualTo(branding);
        assertThat(storefront.getSlugCooldowns()).isEmpty();
        assertThat(storefront.getEvents().getLast()).isInstanceOf(StorefrontBrandingUpdatedEvent.class);
    }

    @Test
    void updateBranding_withNewSlug_shouldRecordThirtyDayCooldownAndAllowReclaim() {
        Storefront storefront = draft();
        storefront.activate(now);
        StorefrontSlug oldSlug = storefront.getSlug();
        StorefrontSlug newSlug = new StorefrontSlug("new-shop");

        storefront.updateBranding(new StorefrontName("New Shop"), newSlug, StorefrontBranding.empty(), now);

        assertThat(storefront.getSlug()).isEqualTo(newSlug);
        assertThat(storefront.getSlugCooldowns()).hasSize(1);
        StorefrontSlugCooldown recorded = storefront.getSlugCooldowns().getFirst();
        assertThat(recorded.slug()).isEqualTo(oldSlug);
        assertThat(recorded.expiresAt()).isEqualTo(now.plus(StorefrontSlugPolicy.COOLDOWN_DURATION));

        Instant later = now.plusSeconds(3600);
        storefront.updateBranding(new StorefrontName("Main Again"), oldSlug, StorefrontBranding.empty(), later);

        assertThat(storefront.getSlug()).isEqualTo(oldSlug);
        assertThat(storefront.getSlugCooldowns()).hasSize(1);
        assertThat(storefront.getSlugCooldowns().getFirst().slug()).isEqualTo(newSlug);
    }

    @Test
    void updateBranding_shouldPruneExpiredCooldownsWhenRenamingSlug() {
        StorefrontSlug expiredSlug = new StorefrontSlug("ancient-slug");
        StorefrontSlugCooldown expired = new StorefrontSlugCooldown(
                expiredSlug,
                now.minusSeconds(100),
                now.minusSeconds(1)
        );
        Storefront storefront = new Storefront(
                new CommonId("storefront-1"),
                new CommonId("merchant-1"),
                new StorefrontName("Main Shop"),
                new StorefrontSlug("main-shop"),
                StorefrontBranding.empty(),
                StorefrontStatus.ACTIVE,
                true,
                null,
                List.of(expired),
                now.minusSeconds(200),
                now.minusSeconds(100),
                1
        );

        storefront.updateBranding(
                new StorefrontName("Fresh Shop"),
                new StorefrontSlug("fresh-shop"),
                StorefrontBranding.empty(),
                now
        );

        assertThat(storefront.getSlugCooldowns())
                .extracting(StorefrontSlugCooldown::slug)
                .containsExactly(new StorefrontSlug("main-shop"));
    }

    private Storefront draft() {
        return Storefront.createDraft(
                new CommonId("storefront-1"),
                new CommonId("merchant-1"),
                new StorefrontName("Main Shop"),
                new StorefrontSlug("main-shop"),
                now
        );
    }
}
