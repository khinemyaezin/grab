package com.identity.domain;

import com.grab.archunit.DomainArchRules;
import org.junit.jupiter.api.Test;

class IdentityDomainArchitectureTest {

    @Test
    void identityDomain_conformsToDomainArchitectureRules() {
        DomainArchRules.checkAll("com.identity.domain");
    }
}
