package com.customer.application;

import com.grab.archunit.ApplicationArchRules;
import org.junit.jupiter.api.Test;

class CustomerApplicationArchitectureTest {

    @Test
    void customerApplication_conformsToApplicationArchitectureRules() {
        ApplicationArchRules.checkAll("com.customer.application");
    }
}
