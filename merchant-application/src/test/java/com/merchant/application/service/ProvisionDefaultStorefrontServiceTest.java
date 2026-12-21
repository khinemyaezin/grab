package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.id.impl.CommonId;
import com.merchant.application.model.write.ProvisionDefaultStorefrontCommand;
import com.merchant.application.model.write.ProvisionDefaultStorefrontResult;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.aggregate.Storefront;
import com.merchant.domain.enums.MerchantType;
import com.merchant.domain.enums.StorefrontStatus;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import com.merchant.domain.port.outbound.StorefrontRepository;
import com.merchant.domain.service.StorefrontProvisioningService;
import com.merchant.domain.service.StorefrontSlugGenerator;
import com.merchant.domain.valueobject.BusinessRegistration;
import com.merchant.domain.valueobject.ContactInformation;
import com.merchant.domain.valueobject.MerchantName;
import com.merchant.domain.valueobject.RegisteredAddress;
import com.merchant.domain.valueobject.StorefrontName;
import com.merchant.domain.valueobject.StorefrontSlug;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProvisionDefaultStorefrontServiceTest {
    private final Instant now = Instant.parse("2026-12-21T00:00:00Z");
    private final MerchantAccountRepository merchants = mock(MerchantAccountRepository.class);
    private final StorefrontRepository storefronts = mock(StorefrontRepository.class);
    private final StorefrontProvisioningService provisioningService = new StorefrontProvisioningService();
    private final StorefrontSlugGenerator slugGenerator = new StorefrontSlugGenerator();
    private final IdGenerator ids = mock(IdGenerator.class);
    private final ProvisionDefaultStorefrontService service = new ProvisionDefaultStorefrontService(
            merchants, storefronts, provisioningService, slugGenerator, ids);

    @Test
    void execute_createsActiveDefaultStorefrontWhenOperationalAndAbsent() {
        MerchantAccount merchant = activeMerchant("mer-1", "Urban Wear");
        Id merchantId = merchant.getId();
        Id storefrontId = new CommonId("sf-1");
        when(merchants.findById(merchantId)).thenReturn(Optional.of(merchant));
        when(storefronts.findDefaultByMerchantId(merchantId)).thenReturn(Optional.empty());
        when(storefronts.existsSlug(new StorefrontSlug("urban-wear"), null)).thenReturn(false);
        when(ids.generateId()).thenReturn(storefrontId);
        when(storefronts.save(any(Storefront.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProvisionDefaultStorefrontCommand command =
                new ProvisionDefaultStorefrontCommand(merchantId, "THIRD_PARTY", 0, null, now);
        ProvisionDefaultStorefrontResult result = service.execute(command);

        assertThat(result.created()).isTrue();
        assertThat(result.skipped()).isFalse();
        assertThat(result.slugCollision()).isFalse();
        assertThat(result.storefrontId()).isEqualTo(storefrontId);
        assertThat(result.slug()).isEqualTo("urban-wear");
        verify(storefronts).save(argThat(saved ->
                saved.isDefaultStorefront()
                        && saved.getStatus() == StorefrontStatus.ACTIVE
                        && saved.getSlug().value().equals("urban-wear")));
    }

    @Test
    void execute_returnsExistingDefaultStorefrontIdempotently() {
        MerchantAccount merchant = activeMerchant("mer-1", "Urban Wear");
        Id merchantId = merchant.getId();
        Storefront existing = Storefront.createDefaultActive(
                new CommonId("sf-existing"),
                merchantId,
                new StorefrontName("Urban Wear"),
                new StorefrontSlug("urban-wear"),
                now
        );
        when(merchants.findById(merchantId)).thenReturn(Optional.of(merchant));
        when(storefronts.findDefaultByMerchantId(merchantId)).thenReturn(Optional.of(existing));

        ProvisionDefaultStorefrontCommand command =
                new ProvisionDefaultStorefrontCommand(merchantId, "THIRD_PARTY", 0, null, now);
        ProvisionDefaultStorefrontResult result = service.execute(command);

        assertThat(result.created()).isFalse();
        assertThat(result.skipped()).isFalse();
        assertThat(result.storefrontId()).isEqualTo(existing.getId());
        assertThat(result.slug()).isEqualTo("urban-wear");
        verify(storefronts, never()).save(any());
    }

    @Test
    void execute_skipsDraftMerchant() {
        Id merchantId = new CommonId("mer-draft");
        MerchantAccount draft = MerchantAccount.startDraft(
                merchantId, new CommonId("user-1"), MerchantType.THIRD_PARTY, "SG", "Draft Shop", now);
        when(merchants.findById(merchantId)).thenReturn(Optional.of(draft));

        ProvisionDefaultStorefrontCommand command =
                new ProvisionDefaultStorefrontCommand(merchantId, "THIRD_PARTY", 0, null, now);
        ProvisionDefaultStorefrontResult result = service.execute(command);

        assertThat(result.skipped()).isTrue();
        assertThat(result.created()).isFalse();
        verify(storefronts, never()).save(any());
    }

    @Test
    void execute_reportsSlugCollisionWhenCandidateTaken() {
        MerchantAccount merchant = activeMerchant("mer-2", "Urban Wear");
        Id merchantId = merchant.getId();
        when(merchants.findById(merchantId)).thenReturn(Optional.of(merchant));
        when(storefronts.findDefaultByMerchantId(merchantId)).thenReturn(Optional.empty());
        when(storefronts.existsSlug(new StorefrontSlug("urban-wear"), null)).thenReturn(true);

        ProvisionDefaultStorefrontCommand command =
                new ProvisionDefaultStorefrontCommand(merchantId, "THIRD_PARTY", 0, null, now);
        ProvisionDefaultStorefrontResult result = service.execute(command);

        assertThat(result.slugCollision()).isTrue();
        assertThat(result.created()).isFalse();
        assertThat(result.slug()).isEqualTo("urban-wear");
        verify(storefronts, never()).save(any());
    }

    @Test
    void execute_reportsSlugCollisionWhenCandidateInActiveCooldown() {
        MerchantAccount merchant = activeMerchant("mer-2", "Urban Wear");
        Id merchantId = merchant.getId();
        when(merchants.findById(merchantId)).thenReturn(Optional.of(merchant));
        when(storefronts.findDefaultByMerchantId(merchantId)).thenReturn(Optional.empty());
        when(storefronts.existsSlug(new StorefrontSlug("urban-wear"), null)).thenReturn(false);
        when(storefronts.existsActiveSlugCooldownForOtherStorefront(new StorefrontSlug("urban-wear"), null, now))
                .thenReturn(true);

        ProvisionDefaultStorefrontCommand command =
                new ProvisionDefaultStorefrontCommand(merchantId, "THIRD_PARTY", 0, null, now);
        ProvisionDefaultStorefrontResult result = service.execute(command);

        assertThat(result.slugCollision()).isTrue();
        assertThat(result.created()).isFalse();
        assertThat(result.slug()).isEqualTo("urban-wear");
        verify(storefronts, never()).save(any());
    }

    @Test
    void execute_usesSuffixOnRetryAttempt() {
        MerchantAccount merchant = activeMerchant("mer-2", "Urban Wear");
        Id merchantId = merchant.getId();
        Id storefrontId = new CommonId("sf-2");
        when(merchants.findById(merchantId)).thenReturn(Optional.of(merchant));
        when(storefronts.findDefaultByMerchantId(merchantId)).thenReturn(Optional.empty());
        when(storefronts.existsSlug(new StorefrontSlug("urban-wear-2"), null)).thenReturn(false);
        when(ids.generateId()).thenReturn(storefrontId);
        when(storefronts.save(any(Storefront.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProvisionDefaultStorefrontCommand command =
                new ProvisionDefaultStorefrontCommand(merchantId, "THIRD_PARTY", 1, null, now);
        ProvisionDefaultStorefrontResult result = service.execute(command);

        assertThat(result.created()).isTrue();
        assertThat(result.slug()).isEqualTo("urban-wear-2");
    }

    private MerchantAccount activeMerchant(String id, String displayName) {
        Id merchantId = new CommonId(id);
        Id userId = new CommonId("user-1");
        MerchantAccount merchant = MerchantAccount.startDraft(
                merchantId, userId, MerchantType.THIRD_PARTY, "SG", displayName, now);
        MerchantName name = new MerchantName("Legal " + displayName, displayName);
        BusinessRegistration reg = new BusinessRegistration("SG", "REG-" + id);
        ContactInformation contact = new ContactInformation("owner@example.com", "+6591234567");
        RegisteredAddress address = new RegisteredAddress("1 Main", null, "Singapore", "SG", "123456", "SG");
        merchant.updateProfile(name, reg, contact, address, now);
        merchant.submit(userId, now);
        merchant.approve(new CommonId("reviewer-1"), now);
        return merchant;
    }
}
