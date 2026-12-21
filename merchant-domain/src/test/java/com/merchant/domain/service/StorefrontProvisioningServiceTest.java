package com.merchant.domain.service;

import com.grab.framework.id.impl.CommonId;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.enums.MerchantType;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.valueobject.BusinessRegistration;
import com.merchant.domain.valueobject.ContactInformation;
import com.merchant.domain.valueobject.MerchantName;
import com.merchant.domain.valueobject.RegisteredAddress;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StorefrontProvisioningServiceTest {
    private final Instant now = Instant.parse("2026-09-17T00:00:00Z");
    private final StorefrontProvisioningService service = new StorefrontProvisioningService();

    @Test
    void requireOperational_whenMerchantIsActive_shouldPass() {
        MerchantAccount merchant = MerchantAccount.startDraft(
                new CommonId("merchant-1"),
                new CommonId("applicant-1"),
                MerchantType.THIRD_PARTY,
                "US",
                "Shop",
                now
        );
        MerchantName name = new MerchantName("Legal Name", "Shop");
        BusinessRegistration registration = new BusinessRegistration("MM", "REG-1");
        ContactInformation contact = new ContactInformation("owner@example.com", "+959111111111");
        RegisteredAddress address = new RegisteredAddress("1 Main", null, "Yangon", "Yangon", "11181", "MM");
        merchant.updateProfile(name, registration, contact, address, now);
        merchant.submit(new CommonId("applicant-1"), now);
        merchant.approve(new CommonId("reviewer-1"), now);

        assertThatCode(() -> service.requireOperational(merchant)).doesNotThrowAnyException();
    }

    @Test
    void requireOperational_whenMerchantIsDraft_shouldReject() {
        MerchantAccount merchant = MerchantAccount.startDraft(
                new CommonId("merchant-1"),
                new CommonId("applicant-1"),
                MerchantType.C2C_SELLER,
                "US",
                "Shop",
                now
        );

        assertThatThrownBy(() -> service.requireOperational(merchant))
                .isInstanceOf(MerchantDomainException.class);
    }
}
