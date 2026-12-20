package com.cart.application;

import com.grab.archunit.ApplicationArchRules;
import org.junit.jupiter.api.Test;

class CartApplicationArchitectureTest {

    @Test
    void conformsToArchitectureRules() {
        ApplicationArchRules.checkAll("com.cart.application");
    }
}
