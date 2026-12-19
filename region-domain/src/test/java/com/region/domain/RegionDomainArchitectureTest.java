package com.region.domain;

import com.grab.archunit.DomainArchRules;
import org.junit.jupiter.api.Test;

class RegionDomainArchitectureTest {

    @Test
    void conformsToArchitectureRules() {
        DomainArchRules.checkAll("com.region.domain");
    }
}
