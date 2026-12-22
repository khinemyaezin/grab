package com.pricing.domain.policy;

import com.pricing.domain.exception.PricingDomainError;
import com.pricing.domain.exception.PricingDomainException;
import com.pricing.domain.valueobject.MoneyAmount;

import java.math.BigDecimal;
import java.util.Locale;

public final class C2cPricingPolicy {

    private C2cPricingPolicy() {
    }

    public static void validatePositiveConsumerPrice(MoneyAmount amount) {
        if (amount == null || amount.value().compareTo(BigDecimal.ZERO) <= 0) {
            throw new PricingDomainException(
                    new PricingDomainError.NonPositiveConsumerPrice(),
                    "Consumer price must be strictly positive."
            );
        }
    }

    public static void validateSellerPricingBoundary(String merchantType, boolean hasRules, int lineCount) {
        if (!isC2c(merchantType)) {
            return;
        }
        if (hasRules || lineCount > 1) {
            throw new PricingDomainException(
                    new PricingDomainError.C2cPriceOverrideNotAllowed(),
                    "Casual C2C listings support only a single fixed base-currency price."
            );
        }
    }

    public static boolean isC2c(String merchantType) {
        if (merchantType == null || merchantType.isBlank()) {
            return false;
        }
        String normalized = merchantType.trim().toUpperCase(Locale.ROOT);
        return "C2C_SELLER".equals(normalized) || "C2C".equals(normalized);
    }
}
