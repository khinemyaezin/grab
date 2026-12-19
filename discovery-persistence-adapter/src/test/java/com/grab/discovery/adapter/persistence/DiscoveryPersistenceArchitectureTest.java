package com.grab.discovery.adapter.persistence;

import com.grab.archunit.PersistenceArchRules;
import org.junit.jupiter.api.Test;

class DiscoveryPersistenceArchitectureTest {

    @Test
    void conformsToArchitectureRules() {
        PersistenceArchRules.checkAll("com.grab.discovery.adapter.persistence");
    }
}
