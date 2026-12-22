package com.pricing.domain.policy;

import com.pricing.domain.exception.PricingDomainError;
import com.pricing.domain.exception.PricingDomainException;
import com.pricing.domain.valueobject.MoneyAmount;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class C2cPricingPolicyTest {

    @Test
    void validatePositiveConsumerPrice_rejectsZeroAndAcceptsPositive() {
        assertThatCode(() -> C2cPricingPolicy.validatePositiveConsumerPrice(MoneyAmount.of(new BigDecimal("0.01"))))
                .doesNotThrowAnyException();
        assertThatThrownBy(() -> C2cPricingPolicy.validatePositiveConsumerPrice(MoneyAmount.of(BigDecimal.ZERO)))
                .isInstanceOf(PricingDomainException.class)
                .satisfies(ex -> {
                    PricingDomainException domainEx = (PricingDomainException) ex;
                    assertThat(domainEx.getMessageSource()).isInstanceOf(PricingDomainError.NonPositiveConsumerPrice.class);
                });
    }

    @Test
    void validateSellerPricingBoundary_rejectsOverridesOrMultipleLinesForC2c() {
        assertThatCode(() -> C2cPricingPolicy.validateSellerPricingBoundary("C2C_SELLER", false, 1))
                .doesNotThrowAnyException();
        assertThatCode(() -> C2cPricingPolicy.validateSellerPricingBoundary("THIRD_PARTY", true, 3))
                .doesNotThrowAnyException();
        assertThatThrownBy(() -> C2cPricingPolicy.validateSellerPricingBoundary("C2C_SELLER", true, 1))
                .isInstanceOf(PricingDomainException.class)
                .satisfies(ex -> {
                    PricingDomainException domainEx = (PricingDomainException) ex;
                    assertThat(domainEx.getMessageSource()).isInstanceOf(PricingDomainError.C2cPriceOverrideNotAllowed.class);
                });
        assertThatThrownBy(() -> C2cPricingPolicy.validateSellerPricingBoundary("C2C_SELLER", false, 2))
                .isInstanceOf(PricingDomainException.class);
    }
}
