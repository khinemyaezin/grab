package com.merchant.domain;

import com.grab.archunit.ArchUnitSupport;
import com.grab.archunit.DomainArchRules;
import com.tngtech.archunit.core.domain.JavaClasses;
import org.junit.jupiter.api.Test;

class MerchantDomainArchitectureTest {

    @Test
    void merchantDomain_conformsToDomainArchitectureRules() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses("com.merchant.domain");
        DomainArchRules.noFrameworksOrOuterLayers().check(classes);
        DomainArchRules.noMessagingOrCloudClients().check(classes);
        DomainArchRules.eventsMustBeRecords().check(classes);
        DomainArchRules.domainErrorsMustBeSealedWithRecordSubtypes().check(classes);
        DomainArchRules.aggregatesMustNotHoldPortOrRepositoryFields().check(classes);
        DomainArchRules.policiesAndServicesMustNotDependOnOutboundPorts().check(classes);
    }
}
