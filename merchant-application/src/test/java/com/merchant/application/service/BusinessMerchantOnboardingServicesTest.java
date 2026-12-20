package com.merchant.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.id.impl.CommonId;
import com.merchant.application.exception.MerchantServiceError;
import com.merchant.application.exception.MerchantServiceException;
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
import com.merchant.domain.valueobject.BusinessRegistration;
import com.merchant.domain.valueobject.ContactInformation;
import com.merchant.domain.valueobject.MerchantName;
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
        MerchantRegistrationPolicy policy = new MerchantRegistrationPolicy();
        IdGenerator ids = mock(IdGenerator.class);
        when(ids.generateId()).thenReturn(new CommonId("mer-1p"));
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
    void startApplication_rejectsInactiveRegion() {
        MerchantAccountRepository repo = mock(MerchantAccountRepository.class);
        when(repo.existsOpenApplication(any(), any())).thenReturn(false);
        MerchantRegistrationPolicy policy = new MerchantRegistrationPolicy();
        IdGenerator ids = mock(IdGenerator.class);
        when(ids.generateId()).thenReturn(new CommonId("mer-1"));
        PrimaryMarketRegionPort regions = mock(PrimaryMarketRegionPort.class);
        when(regions.hasActiveRegion("ZZ")).thenReturn(false);

        StartMerchantApplicationService service =
                new StartMerchantApplicationService(repo, policy, ids, regions);

        assertThatThrownBy(() -> service.execute(new StartMerchantApplicationCommand(
                new CommonId("user-1"),
                MerchantType.THIRD_PARTY,
                "Urban Wear",
                " zz "
        )))
                .isInstanceOf(MerchantServiceException.class)
                .satisfies(ex -> assertThat(((MerchantServiceException) ex).getMessageSource())
                        .isInstanceOf(MerchantServiceError.PrimaryMarketRegionUnavailable.class));
    }

    @Test
    void startApplication_createsThirdPartyDraftWhenRegionActiveAndNormalizesCountry() {
        MerchantAccountRepository repo = mock(MerchantAccountRepository.class);
        when(repo.existsOpenApplication(any(), any())).thenReturn(false);
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        MerchantRegistrationPolicy policy = new MerchantRegistrationPolicy();
        IdGenerator ids = mock(IdGenerator.class);
        when(ids.generateId()).thenReturn(new CommonId("mer-1"));
        PrimaryMarketRegionPort regions = mock(PrimaryMarketRegionPort.class);
        when(regions.hasActiveRegion("SG")).thenReturn(true);

        StartMerchantApplicationService service =
                new StartMerchantApplicationService(repo, policy, ids, regions);

        MerchantAccountResult result = service.execute(new StartMerchantApplicationCommand(
                new CommonId("user-1"),
                MerchantType.THIRD_PARTY,
                "  Urban Wear  ",
                " sg "
        ));

        assertThat(result.type()).isEqualTo("THIRD_PARTY");
        assertThat(result.status()).isEqualTo("DRAFT");
        assertThat(result.displayName()).isEqualTo("Urban Wear");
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
                new UpdateMerchantProfileService(repo, new MerchantRegistrationPolicy());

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
    void updateProfile_rejectsDuplicateNormalizedRegistration() {
        Id merchantId = new CommonId("mer-1");
        Id applicantId = new CommonId("user-1");
        MerchantAccount draft = MerchantAccount.startDraft(
                merchantId, applicantId, MerchantType.THIRD_PARTY, "SG", "Urban Wear", Instant.now()
        );
        MerchantAccountRepository repo = mock(MerchantAccountRepository.class);
        when(repo.findById(merchantId)).thenReturn(Optional.of(draft));
        when(repo.existsRegistration(new BusinessRegistration("US", "REG-001"), merchantId)).thenReturn(true);

        UpdateMerchantProfileService service =
                new UpdateMerchantProfileService(repo, new MerchantRegistrationPolicy());

        assertThatThrownBy(() -> service.execute(new UpdateMerchantProfileCommand(
                merchantId,
                applicantId,
                "Urban Wear Pte Ltd",
                "Urban Wear",
                " us ",
                " reg-001 ",
                "OWNER@URBAN.TEST",
                " +6591234567 ",
                null, null, null, null, null, null
        )))
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource())
                        .isInstanceOf(MerchantDomainError.DuplicateRegistration.class));
    }

    @Test
    void submitApplication_returnsRefreshedActiveStatusAfterAutoApproval() {
        Id merchantId = new CommonId("mer-1");
        Id applicantId = new CommonId("user-1");
        Instant now = Instant.now();
        MerchantAccount draft = MerchantAccount.startDraft(
                merchantId, applicantId, MerchantType.THIRD_PARTY, "SG", "Urban Wear", now
        );
        MerchantName name = new MerchantName("Urban Wear Pte Ltd", "Urban Wear");
        BusinessRegistration registration = new BusinessRegistration("SG", "UEN-12345");
        ContactInformation contact = new ContactInformation("owner@urban.test", "+6591234567");
        draft.updateProfile(name, registration, contact, null, now);

        MerchantAccount approved = MerchantAccount.startDraft(
                merchantId, applicantId, MerchantType.THIRD_PARTY, "SG", "Urban Wear", now
        );
        approved.updateProfile(name, registration, contact, null, now);
        approved.submit(applicantId, now);
        approved.approve(applicantId, now);

        MerchantAccountRepository repo = mock(MerchantAccountRepository.class);
        when(repo.findById(merchantId)).thenReturn(Optional.of(draft), Optional.of(approved));
        when(repo.existsRegistration(registration, merchantId)).thenReturn(false);
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        SubmitMerchantApplicationService service =
                new SubmitMerchantApplicationService(repo, new MerchantRegistrationPolicy());

        MerchantAccountResult result = service.execute(
                new SubmitMerchantApplicationCommand(merchantId, applicantId)
        );

        assertThat(result.status()).isEqualTo(MerchantStatus.ACTIVE.name());
        verify(repo).existsRegistration(registration, merchantId);
    }

    @Test
    void submitApplication_rejectsIncompleteDraft() {
        Id merchantId = new CommonId("mer-1");
        Id applicantId = new CommonId("user-1");
        MerchantAccount draft = MerchantAccount.startDraft(
                merchantId, applicantId, MerchantType.THIRD_PARTY, "SG", "Urban Wear", Instant.now()
        );
        MerchantAccountRepository repo = mock(MerchantAccountRepository.class);
        when(repo.findById(merchantId)).thenReturn(Optional.of(draft));

        SubmitMerchantApplicationService service =
                new SubmitMerchantApplicationService(repo, new MerchantRegistrationPolicy());

        assertThatThrownBy(() -> service.execute(new SubmitMerchantApplicationCommand(merchantId, applicantId)))
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource())
                        .isInstanceOf(MerchantDomainError.IncompleteProfile.class));
    }

    @Test
    void submitApplication_rejectsNonApplicantUser() {
        Id merchantId = new CommonId("mer-1");
        Id applicantId = new CommonId("user-1");
        Id otherUserId = new CommonId("user-2");
        MerchantAccount draft = MerchantAccount.startDraft(
                merchantId, applicantId, MerchantType.THIRD_PARTY, "SG", "Urban Wear", Instant.now()
        );
        MerchantAccountRepository repo = mock(MerchantAccountRepository.class);
        when(repo.findById(merchantId)).thenReturn(Optional.of(draft));

        SubmitMerchantApplicationService service =
                new SubmitMerchantApplicationService(repo, new MerchantRegistrationPolicy());

        assertThatThrownBy(() -> service.execute(new SubmitMerchantApplicationCommand(merchantId, otherUserId)))
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource())
                        .isInstanceOf(MerchantDomainError.ApplicantAccessForbidden.class));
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
                new UpdateMerchantProfileService(repo, new MerchantRegistrationPolicy());

        MerchantAccountResult result = service.execute(new UpdateMerchantProfileCommand(
                merchantId,
                applicantId,
                "Urban Wear Pte Ltd",
                null,
                "SG",
                "uen-12345",
                "OWNER@URBAN.TEST",
                "+6591234567",
                null, null, null, null, null, null
        ));

        assertThat(result.legalName()).isEqualTo("Urban Wear Pte Ltd");
        assertThat(result.displayName()).isEqualTo("Urban Wear");
        assertThat(result.contact().email()).isEqualTo("owner@urban.test");
        assertThat(result.registration()).isNotNull();
        assertThat(result.registration().countryCode()).isEqualTo("SG");
        assertThat(result.registration().registrationNumber()).isEqualTo("UEN-12345");
        assertThat(result.registeredAddress()).isNull();
    }
}
