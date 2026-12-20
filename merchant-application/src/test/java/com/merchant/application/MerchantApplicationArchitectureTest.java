package com.merchant.application;

import com.grab.archunit.ApplicationArchRules;
import org.junit.jupiter.api.Test;

class MerchantApplicationArchitectureTest {

    @Test
    void merchantApplication_conformsToApplicationArchitectureRules() {
        ApplicationArchRules.checkAll("com.merchant.application");
    }
}
