package com.region.adapter.persistence;

import com.grab.archunit.PersistenceArchRules;
import org.junit.jupiter.api.Test;

class RegionPersistenceArchitectureTest {

    @Test
    void conformsToArchitectureRules() {
        PersistenceArchRules.checkAll("com.region.adapter.persistence");
    }
}
