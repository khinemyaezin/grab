package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.impl.CommonId;
import com.merchant.application.model.write.AutoApproveMerchantApplicationCommand;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.enums.MerchantStatus;
import com.merchant.domain.enums.MerchantType;
import com.merchant.domain.policy.impl.SystemDefaultMerchantApprovalPolicy;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import com.merchant.domain.valueobject.BusinessRegistration;
import com.merchant.domain.valueobject.ContactInformation;
import com.merchant.domain.valueobject.MerchantName;
import com.merchant.domain.valueobject.RegisteredAddress;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AutoApproveMerchantApplicationServiceTest {

    @Test
    void execute_autoApproveThirdPartyBusinessMerchant() {
        Id merchantId = new CommonId("mer-b2c");
        Id applicantId = new CommonId("user-1");
        MerchantAccount businessMerchant = MerchantAccount.startDraft(
                merchantId, applicantId, MerchantType.THIRD_PARTY, "SG", "Urban Wear", Instant.now()
        );
        businessMerchant.updateProfile(
                new MerchantName("Urban Wear Pte Ltd", "Urban Wear"),
                new BusinessRegistration("SG", "UEN-123"),
                new ContactInformation("owner@urban.test", "+6591234567"),
                null,
                Instant.now()
        );
        businessMerchant.submit(applicantId, Instant.now());

        MerchantAccountRepository repo = mock(MerchantAccountRepository.class);
        when(repo.findById(merchantId)).thenReturn(Optional.of(businessMerchant));

        AutoApproveMerchantApplicationService service =
                new AutoApproveMerchantApplicationService(repo, new SystemDefaultMerchantApprovalPolicy());

        service.execute(new AutoApproveMerchantApplicationCommand(merchantId, applicantId));

        assertThat(businessMerchant.getStatus()).isEqualTo(MerchantStatus.ACTIVE);
        verify(repo).save(any());
    }

    @Test
    void execute_autoApprovesC2CSeller() {
        Id merchantId = new CommonId("mer-c2c");
        Id applicantId = new CommonId("user-2");
        MerchantAccount c2cMerchant = MerchantAccount.startDraft(
                merchantId, applicantId, MerchantType.C2C_SELLER, "SG", "Alex Closet", Instant.now()
        );
        c2cMerchant.updateProfile(
                new MerchantName("Alex Tan", "Alex Closet"),
                null,
                new ContactInformation("alex@test.com", "+6591112222"),
                new RegisteredAddress("12 Orchard Rd", null, "Singapore", null, "238858", "SG"),
                Instant.now()
        );
        c2cMerchant.submit(applicantId, Instant.now());

        MerchantAccountRepository repo = mock(MerchantAccountRepository.class);
        when(repo.findById(merchantId)).thenReturn(Optional.of(c2cMerchant));

        AutoApproveMerchantApplicationService service =
                new AutoApproveMerchantApplicationService(repo, new SystemDefaultMerchantApprovalPolicy());

        service.execute(new AutoApproveMerchantApplicationCommand(merchantId, applicantId));

        assertThat(c2cMerchant.getStatus()).isEqualTo(MerchantStatus.ACTIVE);
        verify(repo).save(c2cMerchant);
    }
}
