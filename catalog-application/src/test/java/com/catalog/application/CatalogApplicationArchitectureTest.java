package com.catalog.application;

import com.grab.archunit.ApplicationArchRules;
import org.junit.jupiter.api.Test;

class CatalogApplicationArchitectureTest {

    @Test
    void conformsToArchitectureRules() {
        ApplicationArchRules.checkAll("com.catalog.application");
    }
}
