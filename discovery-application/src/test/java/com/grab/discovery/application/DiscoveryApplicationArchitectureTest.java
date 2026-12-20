package com.grab.discovery.application;

import com.grab.archunit.ApplicationArchRules;
import org.junit.jupiter.api.Test;

class DiscoveryApplicationArchitectureTest {

    @Test
    void conformsToArchitectureRules() {
        ApplicationArchRules.checkAll("com.grab.discovery.application");
    }
}
