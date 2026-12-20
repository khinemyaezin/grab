package com.pricing.application;

import com.grab.archunit.ApplicationArchRules;
import org.junit.jupiter.api.Test;

class PricingApplicationArchitectureTest {

    @Test
    void conformsToArchitectureRules() {
        ApplicationArchRules.checkAll("com.pricing.application");
    }
}
