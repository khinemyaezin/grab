package com.catalog.domain;

import com.grab.archunit.DomainArchRules;
import org.junit.jupiter.api.Test;

class CatalogDomainArchitectureTest {

    @Test
    void conformsToArchitectureRules() {
        DomainArchRules.checkAll("com.catalog.domain");
    }
}
