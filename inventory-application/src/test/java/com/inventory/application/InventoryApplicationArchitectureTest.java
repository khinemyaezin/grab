package com.inventory.application;

import com.grab.archunit.ApplicationArchRules;
import org.junit.jupiter.api.Test;

class InventoryApplicationArchitectureTest {

    @Test
    void conformsToArchitectureRules() {
        ApplicationArchRules.checkAll("com.inventory.application");
    }
}
