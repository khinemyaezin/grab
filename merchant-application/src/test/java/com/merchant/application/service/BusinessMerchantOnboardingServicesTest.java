package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.id.impl.CommonId;
import com.merchant.application.model.write.MerchantAccountResult;
import com.merchant.application.model.write.StartMerchantApplicationCommand;
import com.merchant.application.model.write.SubmitMerchantApplicationCommand;
import com.merchant.application.model.write.UpdateMerchantProfileCommand;
import com.merchant.application.port.outbound.PrimaryMarketRegionPort;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BusinessMerchantOnboardingServicesTest {

    @Test
    void startApplication_rejectsFirstPartyRetailer() {
        MerchantAccountRepository repo = mock(MerchantAccountRepository.class);
        MerchantRegistrationPolicy policy = new MerchantRegistrationPolicy(repo);
        IdGenerator ids = mock(IdGenerator.class);
        PrimaryMarketRegionPort regions = mock(PrimaryMarketRegionPort.class);

        StartMerchantApplicationService service =
                new StartMerchantApplicationService(repo, policy, ids, regions);

        assertThatThrownBy(() -> service.execute(new StartMerchantApplicationCommand(
                new CommonId("user-1"),
                MerchantType.FIRST_PARTY_RETAILER,
                "1P Shop",
                "SG"
        )))
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource())
                        .isInstanceOf(MerchantDomainError.InvalidField.class));
    }

    @Test
    void startApplication_createsThirdPartyDraftWhenRegionActive() {
        MerchantAccountRepository repo = mock(MerchantAccountRepository.class);
        when(repo.existsOpenApplication(any(), any())).thenReturn(false);
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        MerchantRegistrationPolicy policy = new MerchantRegistrationPolicy(repo);
        IdGenerator ids = mock(IdGenerator.class);
        when(ids.generateId()).thenReturn(new CommonId("mer-1"));
        PrimaryMarketRegionPort regions = mock(PrimaryMarketRegionPort.class);
        when(regions.hasActiveRegion("SG")).thenReturn(true);

        StartMerchantApplicationService service =
                new StartMerchantApplicationService(repo, policy, ids, regions);

        MerchantAccountResult result = service.execute(new StartMerchantApplicationCommand(
                new CommonId("user-1"),
                MerchantType.THIRD_PARTY,
                "Urban Wear",
                "SG"
        ));

        assertThat(result.type()).isEqualTo("THIRD_PARTY");
        assertThat(result.status()).isEqualTo("DRAFT");
        assertThat(result.primaryMarketCountryCode()).isEqualTo("SG");
    }

    @Test
    void updateProfile_requiresBusinessRegistrationForThirdParty() {
        Id merchantId = new CommonId("mer-1");
        Id applicantId = new CommonId("user-1");
        MerchantAccount draft = MerchantAccount.startDraft(
                merchantId, applicantId, MerchantType.THIRD_PARTY, "SG", "Urban Wear", Instant.now()
        );
        MerchantAccountRepository repo = mock(MerchantAccountRepository.class);
        when(repo.findById(merchantId)).thenReturn(Optional.of(draft));

        UpdateMerchantProfileService service =
                new UpdateMerchantProfileService(repo, new MerchantRegistrationPolicy(repo));

        assertThatThrownBy(() -> service.execute(new UpdateMerchantProfileCommand(
                merchantId,
                applicantId,
                "Urban Wear Pte Ltd",
                "Urban Wear",
                null,
                null,
                "owner@urban.test",
                "+6591234567",
                null, null, null, null, null, null
        )))
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource())
                        .isInstanceOf(MerchantDomainError.InvalidField.class));
    }

    @Test
    void submitApplication_movesThirdPartyToPendingReviewAndChecksRegistration() {
        Id merchantId = new CommonId("mer-1");
        Id applicantId = new CommonId("user-1");
        MerchantAccount draft = MerchantAccount.startDraft(
                merchantId, applicantId, MerchantType.THIRD_PARTY, "SG", "Urban Wear", Instant.now()
        );
        draft.updateProfile(
                new com.merchant.domain.valueobject.MerchantName("Urban Wear Pte Ltd", "Urban Wear"),
                new com.merchant.domain.valueobject.BusinessRegistration("SG", "UEN-12345"),
                new com.merchant.domain.valueobject.ContactInformation("owner@urban.test", "+6591234567"),
                null,
                Instant.now()
        );
        MerchantAccountRepository repo = mock(MerchantAccountRepository.class);
        when(repo.findById(merchantId)).thenReturn(Optional.of(draft));
        when(repo.existsRegistration(any(), any())).thenReturn(false);
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        SubmitMerchantApplicationService service =
                new SubmitMerchantApplicationService(repo, new MerchantRegistrationPolicy(repo));

        MerchantAccountResult result = service.execute(
                new SubmitMerchantApplicationCommand(merchantId, applicantId)
        );

        assertThat(result.status()).isEqualTo(MerchantStatus.PENDING_REVIEW.name());
        verify(repo).existsRegistration(any(), any());
    }

    @Test
    void updateProfile_allowsNullAddressAndFallsBackToExistingDisplayNameForThirdParty() {
        Id merchantId = new CommonId("mer-1");
        Id applicantId = new CommonId("user-1");
        MerchantAccount draft = MerchantAccount.startDraft(
                merchantId, applicantId, MerchantType.THIRD_PARTY, "SG", "Urban Wear", Instant.now()
        );
        MerchantAccountRepository repo = mock(MerchantAccountRepository.class);
        when(repo.findById(merchantId)).thenReturn(Optional.of(draft));
        when(repo.existsRegistration(any(), any())).thenReturn(false);
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        UpdateMerchantProfileService service =
                new UpdateMerchantProfileService(repo, new MerchantRegistrationPolicy(repo));

        MerchantAccountResult result = service.execute(new UpdateMerchantProfileCommand(
                merchantId,
                applicantId,
                "Urban Wear Pte Ltd",
                null,
                "SG",
                "UEN-12345",
                "owner@urban.test",
                "+6591234567",
                null, null, null, null, null, null
        ));

        assertThat(result.legalName()).isEqualTo("Urban Wear Pte Ltd");
        assertThat(result.displayName()).isEqualTo("Urban Wear");
        assertThat(result.registration()).isNotNull();
        assertThat(result.registration().countryCode()).isEqualTo("SG");
        assertThat(result.registration().registrationNumber()).isEqualTo("UEN-12345");
        assertThat(result.registeredAddress()).isNull();
    }
}
