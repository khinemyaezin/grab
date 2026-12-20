package com.pricing.domain;

import com.grab.archunit.DomainArchRules;
import org.junit.jupiter.api.Test;

class PricingDomainArchitectureTest {

    @Test
    void conformsToArchitectureRules() {
        DomainArchRules.checkAll("com.pricing.domain");
    }
}
