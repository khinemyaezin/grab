package com.merchant.domain.valueobject;

import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;

import java.util.Locale;

public record BusinessRegistration(
        String countryCode,
        String registrationNumber) {
    public BusinessRegistration {
        if (countryCode == null || !countryCode.trim().matches("[A-Za-z]{2}")) {
            throw invalid("registrationCountryCode");
        }
        if (registrationNumber == null || registrationNumber.isBlank()) {
            throw invalid("registrationNumber");
        }
        countryCode = countryCode.trim().toUpperCase(Locale.ROOT);
        registrationNumber = registrationNumber.trim().toUpperCase(Locale.ROOT);
    }

    public static BusinessRegistration fromNullable(String countryCode, String registrationNumber) {
        boolean countryBlank = countryCode == null || countryCode.isBlank();
        boolean numberBlank = registrationNumber == null || registrationNumber.isBlank();
        if (countryBlank && numberBlank) {
            return null;
        }
        return new BusinessRegistration(countryCode, registrationNumber);
    }

    private static MerchantDomainException invalid(String field) {
        MerchantDomainError error = new MerchantDomainError.InvalidField(field);
        return new MerchantDomainException(error, field + " is invalid");
    }
}
