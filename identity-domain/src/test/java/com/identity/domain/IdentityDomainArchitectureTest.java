package com.identity.domain;

import com.grab.archunit.ArchUnitSupport;
import com.grab.archunit.DomainArchRules;
import com.tngtech.archunit.core.domain.JavaClasses;
import org.junit.jupiter.api.Test;

class IdentityDomainArchitectureTest {

    @Test
    void identityDomain_conformsToDomainArchitectureRules() {
        DomainArchRules.checkAll("com.identity.domain");
        JavaClasses classes = ArchUnitSupport.importProductionClasses("com.identity.domain");
        DomainArchRules.aggregatesMustExtendAggregateRootOrEntity().check(classes);
    }
}
