package com.cart.domain;

import com.grab.archunit.DomainArchRules;
import org.junit.jupiter.api.Test;

class CartDomainArchitectureTest {

    @Test
    void conformsToArchitectureRules() {
        DomainArchRules.checkAll("com.cart.domain");
    }
}
