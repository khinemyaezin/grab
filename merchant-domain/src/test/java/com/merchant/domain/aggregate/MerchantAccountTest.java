package com.merchant.domain.aggregate;

import com.grab.framework.id.impl.CommonId;
import com.merchant.domain.enums.MerchantStatus;
import com.merchant.domain.enums.MerchantType;
import com.merchant.domain.event.MerchantApprovedEvent;
import com.merchant.domain.event.MerchantApplicationStartedEvent;
import com.merchant.domain.event.MerchantProfileUpdatedEvent;
import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.valueobject.BusinessRegistration;
import com.merchant.domain.valueobject.ContactInformation;
import com.merchant.domain.valueobject.LifecycleReason;
import com.merchant.domain.valueobject.MerchantName;
import com.merchant.domain.valueobject.RegisteredAddress;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MerchantAccountTest {
    private final Instant now = Instant.parse("2026-06-28T00:00:00Z");

    @Test
    void startDraft_shouldRejectFirstPartyRetailer() {
        assertThatThrownBy(() -> draft(MerchantType.FIRST_PARTY_RETAILER))
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource())
                        .isInstanceOf(MerchantDomainError.InvalidField.class));
    }

    @Test
    void startDraft_shouldCreateDraftWithoutCreatingOtherResources() {
        MerchantAccount merchant = draft(MerchantType.THIRD_PARTY);

        assertThat(merchant.getStatus()).isEqualTo(MerchantStatus.DRAFT);
        assertThat(merchant.getRegistration()).isNull();
        assertThat(merchant.getEvents().getFirst()).isInstanceOf(MerchantApplicationStartedEvent.class);
    }

    @Test
    void updateProfile_shouldRequireBusinessRegistrationForThirdParty() {
        MerchantAccount merchant = draft(MerchantType.THIRD_PARTY);

        assertThatThrownBy(() -> merchant.updateProfile(
                new MerchantName("Legal Name", "Display Name"), null, contact(), null, now
        ))
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource())
                        .isInstanceOf(MerchantDomainError.InvalidField.class));
    }

    @Test
    void resolveProfileName_shouldPreserveExistingDisplayNameWhenBlank() {
        MerchantAccount merchant = draft(MerchantType.THIRD_PARTY);

        MerchantName resolved = merchant.resolveProfileName("Legal Co", "   ");

        assertThat(resolved.legalName()).isEqualTo("Legal Co");
        assertThat(resolved.displayName()).isEqualTo("Display Name");
    }

    @Test
    void approve_pendingMerchant_shouldActivateAndEmitEvent() {
        MerchantAccount merchant = pendingMerchant();

        merchant.approve(user("reviewer-1"), now.plusSeconds(30));

        assertThat(merchant.isOperational()).isTrue();
        MerchantApprovedEvent event = (MerchantApprovedEvent) merchant.getEvents().getLast();
        assertThat(event.merchantType()).isEqualTo(MerchantType.THIRD_PARTY.name());
    }

    @Test
    void approve_draftMerchant_shouldRejectTransition() {
        assertThatThrownBy(() -> draft(MerchantType.THIRD_PARTY).approve(user("reviewer-1"), now))
                .isInstanceOf(MerchantDomainException.class);
    }

    @Test
    void requestChanges_thenResubmit_shouldReturnToReview() {
        MerchantAccount merchant = pendingMerchant();
        merchant.requestChanges(user("reviewer-1"), new LifecycleReason("Fix address"), now);
        merchant.updateProfile(
                new MerchantName("Legal Name", "Display Name"), registration(), contact(), address(), now
        );

        merchant.submit(user("applicant-1"), now);

        assertThat(merchant.getStatus()).isEqualTo(MerchantStatus.PENDING_REVIEW);
    }

    @Test
    void updateProfile_emitsMerchantProfileUpdatedEvent() {
        MerchantAccount merchant = draft(MerchantType.THIRD_PARTY);

        merchant.updateProfile(new MerchantName(null, "Updated Shop"), registration(), contact(), null, now.plusSeconds(5));

        MerchantProfileUpdatedEvent event = (MerchantProfileUpdatedEvent) merchant.getEvents().getLast();
        assertThat(event.aggregateVersion()).isEqualTo(1L);
        assertThat(event.merchantName()).isEqualTo("Updated Shop");
    }

    @Test
    void rejectedMerchant_shouldBeTerminal() {
        MerchantAccount merchant = pendingMerchant();
        merchant.reject(user("reviewer-1"), new LifecycleReason("Not eligible"), now);

        assertThatThrownBy(() -> merchant.submit(user("applicant-1"), now))
                .isInstanceOf(MerchantDomainException.class);
    }

    @Test
    void suspendedMerchant_canReactivateThenClose() {
        MerchantAccount merchant = pendingMerchant();
        merchant.approve(user("reviewer-1"), now);
        merchant.suspend(user("operator-1"), new LifecycleReason("Compliance review"), now);
        merchant.reactivate(user("operator-1"), now);
        merchant.close(user("operator-1"), new LifecycleReason("Requested closure"), now);

        assertThat(merchant.getStatus()).isEqualTo(MerchantStatus.CLOSED);
        assertThatThrownBy(() -> merchant.reactivate(user("operator-1"), now))
                .isInstanceOf(MerchantDomainException.class);
    }

    @Test
    void c2cSeller_submitWithoutAddress_shouldFailIncompleteProfile() {
        MerchantAccount c2c = draft(MerchantType.C2C_SELLER);

        assertThatThrownBy(() -> c2c.updateProfile(new MerchantName("Alex Tan", "Alex Closet"), null, contact(), null, now))
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource())
                        .isInstanceOf(MerchantDomainError.InvalidField.class));
    }

    @Test
    void c2cSeller_submitWithAddressAndNoBusinessRegistration_shouldSucceed() {
        MerchantAccount c2c = draft(MerchantType.C2C_SELLER);
        c2c.updateProfile(new MerchantName("Alex Tan", "Alex Closet"), null, contact(), address(), now);

        c2c.submit(user("applicant-1"), now);

        assertThat(c2c.getStatus()).isEqualTo(MerchantStatus.PENDING_REVIEW);
    }

    @Test
    void c2cSeller_requireSupportsTeamManagement_shouldThrowForbidden() {
        MerchantAccount c2c = draft(MerchantType.C2C_SELLER);
        MerchantAccount b2c = draft(MerchantType.THIRD_PARTY);

        b2c.requireSupportsTeamManagement();
        assertThatThrownBy(c2c::requireSupportsTeamManagement)
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource().code())
                        .isEqualTo("mer.domain.team_management_not_supported"));
    }

    @Test
    void requireReadyForTeamManagement_shouldEnforceOperationalAndMerchantType() {
        MerchantAccount draftB2c = draft(MerchantType.THIRD_PARTY);
        assertThat(draftB2c.canManageTeam()).isFalse();
        assertThatThrownBy(draftB2c::requireReadyForTeamManagement)
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource().code())
                        .isEqualTo("mer.domain.merchant_not_operational"));

        MerchantAccount activeB2c = pendingMerchant();
        activeB2c.approve(user("reviewer-1"), now);
        assertThat(activeB2c.canManageTeam()).isTrue();
        activeB2c.requireReadyForTeamManagement();

        MerchantAccount activeC2c = draft(MerchantType.C2C_SELLER);
        activeC2c.updateProfile(new MerchantName("Alex Tan", "Alex Closet"), null, contact(), address(), now);
        activeC2c.submit(user("applicant-1"), now);
        activeC2c.approve(user("reviewer-1"), now);
        assertThat(activeC2c.canManageTeam()).isFalse();
        assertThatThrownBy(activeC2c::requireReadyForTeamManagement)
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource().code())
                        .isEqualTo("mer.domain.team_management_not_supported"));
    }

    @Test
    void startDraft_shouldEmitTrimmedDisplayNameInEvent() {
        MerchantAccount merchant = MerchantAccount.startDraft(
                user("merchant-1"),
                user("applicant-1"),
                MerchantType.THIRD_PARTY,
                "us",
                "  Display Name  ",
                now
        );

        MerchantApplicationStartedEvent event = (MerchantApplicationStartedEvent) merchant.getEvents().getFirst();
        assertThat(event.merchantName()).isEqualTo("Display Name");
        assertThat(merchant.getPrimaryMarketCountryCode()).isEqualTo("US");
    }

    private MerchantAccount pendingMerchant() {
        MerchantAccount merchant = draft(MerchantType.THIRD_PARTY);
        merchant.updateProfile(
                new MerchantName("Legal Name", "Display Name"), registration(), contact(), address(), now
        );
        merchant.submit(user("applicant-1"), now);
        return merchant;
    }

    private MerchantAccount draft(MerchantType type) {
        return MerchantAccount.startDraft(user("merchant-1"), user("applicant-1"), type, "US", "Display Name", now);
    }

    private BusinessRegistration registration() {
        return new BusinessRegistration("MM", "REG-001");
    }

    private ContactInformation contact() {
        return new ContactInformation("owner@example.com", "+959123456789");
    }

    private RegisteredAddress address() {
        return new RegisteredAddress("1 Main Road", null, "Yangon", "Yangon", "11181", "MM");
    }

    private CommonId user(String value) {
        return new CommonId(value);
    }
}
