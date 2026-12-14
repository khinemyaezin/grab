package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.impl.CommonId;
import com.merchant.application.model.read.GetC2CApplicationQuery;
import com.merchant.application.model.read.GetC2CApplicationResult;
import com.merchant.application.model.read.MerchantAccountView;
import com.merchant.application.model.write.MerchantAccountResult;
import com.merchant.application.model.write.UpdateMerchantProfileCommand;
import com.merchant.application.port.outbound.MerchantAccountQueryPort;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.enums.MerchantStatus;
import com.merchant.domain.enums.MerchantType;
import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import com.merchant.domain.service.MerchantRegistrationPolicy;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class C2cMerchantOnboardingServicesTest {

    @Test
    void updateProfile_rejectsMissingAddressForC2CSellerInsteadOfSwallowing() {
        Id merchantId = new CommonId("mer-c2c");
        Id applicantId = new CommonId("user-1");
        MerchantAccount draft = MerchantAccount.startDraft(
                merchantId, applicantId, MerchantType.C2C_SELLER, "SG", "Alex Closet", Instant.now()
        );
        MerchantAccountRepository repo = mock(MerchantAccountRepository.class);
        when(repo.findById(merchantId)).thenReturn(Optional.of(draft));

        UpdateMerchantProfileService service =
                new UpdateMerchantProfileService(repo, new MerchantRegistrationPolicy(repo));

        assertThatThrownBy(() -> service.execute(new UpdateMerchantProfileCommand(
                merchantId, applicantId,
                "Alex Tan", "Alex Closet",
                null, null,
                "alex@test.com", "+6591112222",
                null, null, null, null, null, null
        )))
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource())
                        .isInstanceOf(MerchantDomainError.InvalidField.class));
    }

    @Test
    void updateProfile_rejectsPartialInvalidAddressInsteadOfSavingNull() {
        Id merchantId = new CommonId("mer-c2c");
        Id applicantId = new CommonId("user-1");
        MerchantAccount draft = MerchantAccount.startDraft(
                merchantId, applicantId, MerchantType.C2C_SELLER, "SG", "Alex Closet", Instant.now()
        );
        MerchantAccountRepository repo = mock(MerchantAccountRepository.class);
        when(repo.findById(merchantId)).thenReturn(Optional.of(draft));

        UpdateMerchantProfileService service =
                new UpdateMerchantProfileService(repo, new MerchantRegistrationPolicy(repo));

        assertThatThrownBy(() -> service.execute(new UpdateMerchantProfileCommand(
                merchantId, applicantId,
                "Alex Tan", "Alex Closet",
                null, null,
                "alex@test.com", "+6591112222",
                "12 Orchard Rd", null, null, null, null, "SG"
        )))
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource())
                        .isInstanceOf(MerchantDomainError.InvalidField.class));
    }

    @Test
    void updateProfile_savesValidAddressForC2CSellerWithoutBusinessRegistration() {
        Id merchantId = new CommonId("mer-c2c");
        Id applicantId = new CommonId("user-1");
        MerchantAccount draft = MerchantAccount.startDraft(
                merchantId, applicantId, MerchantType.C2C_SELLER, "SG", "Alex Closet", Instant.now()
        );
        MerchantAccountRepository repo = mock(MerchantAccountRepository.class);
        when(repo.findById(merchantId)).thenReturn(Optional.of(draft));
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        UpdateMerchantProfileService service =
                new UpdateMerchantProfileService(repo, new MerchantRegistrationPolicy(repo));

        MerchantAccountResult result = service.execute(new UpdateMerchantProfileCommand(
                merchantId, applicantId,
                "Alex Tan", "Alex Closet",
                null, null,
                "alex@test.com", "+6591112222",
                "12 Orchard Rd", "#04-01", "Singapore", "Central", "238858", "sg"
        ));

        assertThat(result.registeredAddress()).isNotNull();
        assertThat(result.registeredAddress().line1()).isEqualTo("12 Orchard Rd");
        assertThat(result.registeredAddress().countryCode()).isEqualTo("SG");
    }

    @Test
    void getC2CApplication_returnsSavedAddressAndCompletionFlags() {
        MerchantAccountQueryPort queryPort = mock(MerchantAccountQueryPort.class);
        Instant now = Instant.now();
        MerchantAccountView view = new MerchantAccountView(
                "mer-c2c", "user-1", MerchantType.C2C_SELLER, "SG",
                "Alex Tan", "Alex Closet",
                null, null,
                "alex@test.com", "+6591112222",
                "12 Orchard Rd", null, "Singapore", null, "238858", "SG",
                MerchantStatus.DRAFT, null, null, null, now, now, 1L
        );
        when(queryPort.findByApplicantUserIdAndType("user-1", MerchantType.C2C_SELLER))
                .thenReturn(Optional.of(view));

        GetC2CApplicationService service = new GetC2CApplicationService(queryPort);
        GetC2CApplicationResult result =
                service.execute(new GetC2CApplicationQuery(new CommonId("user-1")));

        assertThat(result.completedBasicInfo()).isTrue();
        assertThat(result.completedContactInfo()).isTrue();
        assertThat(result.completedAddressInfo()).isTrue();
        assertThat(result.addressLine1()).isEqualTo("12 Orchard Rd");
        assertThat(result.addressPostalCode()).isEqualTo("238858");
    }
}
