package com.merchant.domain.service;

import com.grab.framework.id.Id;
import com.merchant.domain.enums.MerchantType;
import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;
import com.merchant.domain.valueobject.BusinessRegistration;

public final class MerchantRegistrationPolicy {

    public void requireNoOpenApplication(Id applicantUserId, MerchantType type, boolean hasOpenApplication) {
        if (hasOpenApplication) {
            String applicantIdValue = applicantUserId.getValue();
            String typeName = type.name();
            MerchantDomainError error = new MerchantDomainError.DuplicateOpenApplication(applicantIdValue, typeName);
            throw new MerchantDomainException(error, "An open merchant application already exists");
        }
    }

    public void requireRegistrationAvailable(BusinessRegistration registration, boolean registrationTaken) {
        if (registration != null && registrationTaken) {
            String countryCode = registration.countryCode();
            String registrationNumber = registration.registrationNumber();
            MerchantDomainError error = new MerchantDomainError.DuplicateRegistration(countryCode, registrationNumber);
            throw new MerchantDomainException(error, "Business registration is already used");
        }
    }
}
