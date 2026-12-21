package com.saleschannel.domain;

import com.grab.archunit.ArchUnitSupport;
import com.grab.archunit.DomainArchRules;
import com.tngtech.archunit.core.domain.JavaClasses;
import org.junit.jupiter.api.Test;

class SalesChannelDomainArchitectureTest {

    @Test
    void conformsToArchitectureRules() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses("com.saleschannel.domain");
        DomainArchRules.noFrameworksOrOuterLayers().check(classes);
        DomainArchRules.noMessagingOrCloudClients().check(classes);
        DomainArchRules.eventsMustBeRecords().check(classes);
        DomainArchRules.domainErrorsMustBeSealedWithRecordSubtypes().check(classes);
        DomainArchRules.aggregatesMustNotHoldPortOrRepositoryFields().check(classes);
        DomainArchRules.policiesAndServicesMustNotDependOnOutboundPorts().check(classes);
    }
}
