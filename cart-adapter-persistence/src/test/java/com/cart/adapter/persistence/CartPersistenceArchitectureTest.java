package com.cart.adapter.persistence;

import com.grab.archunit.PersistenceArchRules;
import org.junit.jupiter.api.Test;

class CartPersistenceArchitectureTest {

    @Test
    void conformsToArchitectureRules() {
        PersistenceArchRules.checkAll("com.cart.adapter.persistence");
    }
}
