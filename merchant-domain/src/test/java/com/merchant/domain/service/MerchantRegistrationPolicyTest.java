package com.merchant.domain.service;

import com.grab.framework.id.impl.CommonId;
import com.merchant.domain.enums.MerchantType;
import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.valueobject.BusinessRegistration;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MerchantRegistrationPolicyTest {

    private final MerchantRegistrationPolicy policy = new MerchantRegistrationPolicy();

    @Test
    void requireNoOpenApplication_whenConflictExists_shouldReject() {
        assertThatThrownBy(() -> policy.requireNoOpenApplication(
                new CommonId("applicant-1"), MerchantType.THIRD_PARTY, true
        ))
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource())
                        .isInstanceOf(MerchantDomainError.DuplicateOpenApplication.class));
    }

    @Test
    void requireNoOpenApplication_whenNoConflict_shouldPass() {
        assertThatCode(() -> policy.requireNoOpenApplication(
                new CommonId("applicant-1"), MerchantType.THIRD_PARTY, false
        )).doesNotThrowAnyException();
    }

    @Test
    void requireRegistrationAvailable_whenTaken_shouldReject() {
        BusinessRegistration registration = new BusinessRegistration("US", "REG-001");

        assertThatThrownBy(() -> policy.requireRegistrationAvailable(registration, true))
                .isInstanceOf(MerchantDomainException.class)
                .satisfies(ex -> assertThat(((MerchantDomainException) ex).getMessageSource())
                        .isInstanceOf(MerchantDomainError.DuplicateRegistration.class));
    }

    @Test
    void requireRegistrationAvailable_whenAvailable_shouldPass() {
        BusinessRegistration registration = new BusinessRegistration("US", "REG-001");

        assertThatCode(() -> policy.requireRegistrationAvailable(registration, false))
                .doesNotThrowAnyException();
    }
}
