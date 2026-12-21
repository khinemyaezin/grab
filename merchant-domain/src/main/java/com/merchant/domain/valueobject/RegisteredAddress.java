package com.merchant.domain.valueobject;

import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;

import java.util.Locale;

public record RegisteredAddress(
        String line1,
        String line2,
        String city,
        String region,
        String postalCode,
        String countryCode
) {
    public RegisteredAddress {
        line1 = required(line1, "addressLine1");
        line2 = optional(line2);
        city = required(city, "addressCity");
        region = optional(region);
        postalCode = required(postalCode, "addressPostalCode");
        if (countryCode == null || !countryCode.trim().matches("[A-Za-z]{2}")) {
            throw invalid("addressCountryCode");
        }
        countryCode = countryCode.trim().toUpperCase(Locale.ROOT);
    }

    public static RegisteredAddress fromNullable(
            String line1,
            String line2,
            String city,
            String region,
            String postalCode,
            String countryCode
    ) {
        boolean allBlank = isBlank(line1)
                && isBlank(line2)
                && isBlank(city)
                && isBlank(region)
                && isBlank(postalCode)
                && isBlank(countryCode);
        if (allBlank) {
            return null;
        }
        return new RegisteredAddress(line1, line2, city, region, postalCode, countryCode);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static String required(String value, String field) {
        if (value == null || value.isBlank()) throw invalid(field);
        return value.trim();
    }

    private static String optional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static MerchantDomainException invalid(String field) {
        return new MerchantDomainException(new MerchantDomainError.InvalidField(field), field + " is invalid");
    }
}
