package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.id.impl.CommonId;
import com.merchant.application.model.write.CreateStorefrontCommand;
import com.merchant.application.model.write.StorefrontResult;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.aggregate.Storefront;
import com.merchant.domain.enums.MerchantType;
import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.policy.StorefrontSlugPolicy;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import com.merchant.domain.port.outbound.StorefrontRepository;
import com.merchant.domain.service.StorefrontProvisioningService;
import com.merchant.domain.valueobject.BusinessRegistration;
import com.merchant.domain.valueobject.ContactInformation;
import com.merchant.domain.valueobject.MerchantName;
import com.merchant.domain.valueobject.RegisteredAddress;
import com.merchant.domain.valueobject.StorefrontSlug;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CreateStorefrontServiceTest {
    private final Instant now = Instant.parse("2026-12-21T00:00:00Z");
    private final MerchantAccountRepository merchants = mock(MerchantAccountRepository.class);
    private final StorefrontRepository storefronts = mock(StorefrontRepository.class);
    private final StorefrontProvisioningService provisioningService = new StorefrontProvisioningService();
    private final StorefrontSlugPolicy slugPolicy = new StorefrontSlugPolicy();
    private final IdGenerator ids = mock(IdGenerator.class);
    private final CreateStorefrontService service =
            new CreateStorefrontService(merchants, storefronts, provisioningService, slugPolicy, ids);

    @Test
    void execute_rejectsDuplicateSlug() {
        MerchantAccount merchant = activeMerchant();
        Id merchantId = merchant.getId();
        when(merchants.findById(merchantId)).thenReturn(Optional.of(merchant));
        when(storefronts.existsSlug(new StorefrontSlug("taken-slug"), null)).thenReturn(true);

        CreateStorefrontCommand command = new CreateStorefrontCommand(merchantId, "My Shop", "taken-slug");

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(MerchantDomainException.class);
        verify(storefronts, never()).save(any());
    }

    @Test
    void execute_rejectsReservedSlug() {
        MerchantAccount merchant = activeMerchant();
        Id merchantId = merchant.getId();
        when(merchants.findById(merchantId)).thenReturn(Optional.of(merchant));

        CreateStorefrontCommand command = new CreateStorefrontCommand(merchantId, "Admin", "admin");

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(MerchantDomainException.class)
                .extracting(ex -> ((MerchantDomainException) ex).getMessageSource())
                .isInstanceOf(MerchantDomainError.ReservedSlug.class);
        verify(storefronts, never()).save(any());
    }

    @Test
    void execute_createsDraftStorefrontWhenSlugAvailable() {
        MerchantAccount merchant = activeMerchant();
        Id merchantId = merchant.getId();
        Id storefrontId = new CommonId("sf-1");
        when(merchants.findById(merchantId)).thenReturn(Optional.of(merchant));
        when(storefronts.existsSlug(new StorefrontSlug("fresh-slug"), null)).thenReturn(false);
        when(storefronts.existsActiveSlugCooldownForOtherStorefront(eq(new StorefrontSlug("fresh-slug")), isNull(), any()))
                .thenReturn(false);
        when(ids.generateId()).thenReturn(storefrontId);
        when(storefronts.save(any(Storefront.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CreateStorefrontCommand command = new CreateStorefrontCommand(merchantId, "My Shop", "fresh-slug");
        StorefrontResult result = service.execute(command);

        assertThat(result.storefrontId()).isEqualTo("sf-1");
        assertThat(result.slug()).isEqualTo("fresh-slug");
        assertThat(result.status()).isEqualTo("DRAFT");
    }

    private MerchantAccount activeMerchant() {
        Id merchantId = new CommonId("mer-1");
        Id userId = new CommonId("user-1");
        MerchantAccount merchant = MerchantAccount.startDraft(
                merchantId, userId, MerchantType.THIRD_PARTY, "SG", "My Shop", now);
        MerchantName name = new MerchantName("Legal My Shop", "My Shop");
        BusinessRegistration reg = new BusinessRegistration("SG", "REG-1");
        ContactInformation contact = new ContactInformation("owner@example.com", "+6591234567");
        RegisteredAddress address = new RegisteredAddress("1 Main", null, "Singapore", "SG", "123456", "SG");
        merchant.updateProfile(name, reg, contact, address, now);
        merchant.submit(userId, now);
        merchant.approve(new CommonId("reviewer-1"), now);
        return merchant;
    }
}
