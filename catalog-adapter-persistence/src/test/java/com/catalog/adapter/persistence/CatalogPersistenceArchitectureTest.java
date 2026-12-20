package com.catalog.adapter.persistence;

import com.grab.archunit.PersistenceArchRules;
import org.junit.jupiter.api.Test;

class CatalogPersistenceArchitectureTest {

    @Test
    void conformsToArchitectureRules() {
        PersistenceArchRules.checkAll("com.catalog.adapter.persistence");
    }
}
