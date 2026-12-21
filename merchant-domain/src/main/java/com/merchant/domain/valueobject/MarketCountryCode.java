package com.merchant.domain.valueobject;

import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;

import java.util.Locale;

public record MarketCountryCode(String value) {
    public MarketCountryCode {
        if (value == null) {
            throw invalid();
        }
        String trimmed = value.trim();
        if (!trimmed.matches("[A-Za-z]{2}")) {
            throw invalid();
        }
        value = trimmed.toUpperCase(Locale.ROOT);
    }

    private static MerchantDomainException invalid() {
        MerchantDomainError error = new MerchantDomainError.InvalidField("primaryMarketCountryCode");
        return new MerchantDomainException(error, "primaryMarketCountryCode is invalid");
    }
}
