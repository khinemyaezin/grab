package com.region.application;

import com.grab.archunit.ApplicationArchRules;
import org.junit.jupiter.api.Test;

class RegionApplicationArchitectureTest {

    @Test
    void conformsToArchitectureRules() {
        ApplicationArchRules.checkAll("com.region.application");
    }
}
