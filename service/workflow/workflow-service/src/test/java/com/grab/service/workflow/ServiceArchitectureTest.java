package com.grab.service.workflow;

import com.grab.archunit.ArchUnitSupport;
import com.grab.archunit.DomainServiceArchRules;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.library.freeze.FreezingArchRule;
import org.junit.jupiter.api.Test;

class ServiceArchitectureTest {

    private static final String PACKAGE = "com.grab.service.workflow";

    @Test
    void serviceDoesNotDependOnRemovedMonolithOrHateoasAndConfinesWebAnnotations() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        DomainServiceArchRules.webAnnotationsOnlyInInboundHttpAdapters().check(classes);
        DomainServiceArchRules.noHateoasOrRemovedMonolith().check(classes);
    }

    @Test
    void inboundHttpEventAndSchedulingAdaptersUseOnlyWorkflowBuses() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        DomainServiceArchRules.checkInboundAdaptersUseScopedBuses(classes, "workflowCommandBus", "workflowQueryBus");
    }

    @Test
    void scheduledMethodsAreClassifiedAndClusterSingletonClassesHoldExecutor() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        DomainServiceArchRules.scheduledMethodsMustBeClassified().check(classes);
    }

    @Test
    void transactionalProhibitedOnBoundaryTypes() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        DomainServiceArchRules.transactionalProhibitedOnBoundaryTypes().check(classes);
    }

    @Test
    void kafkaAndRedpandaClientsConfinedToSharedRuntimeConfig() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        DomainServiceArchRules.kafkaAndRedpandaConfinedToSharedRuntimeConfig(PACKAGE).check(classes);
    }

    @Test
    void internalConfigAndHttpBoundaries_mustBeRespected() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        DomainServiceArchRules.noAdaptersOrPortImplementationsInConfig(PACKAGE).check(classes);
        DomainServiceArchRules.sharedInternalConfigMustNotDependOnDomainAdaptersOrOutboundPorts(PACKAGE).check(classes);
        DomainServiceArchRules.inboundHttpAdaptersMustNotInjectRepositoriesHandlersOrUseCases().check(classes);
        DomainServiceArchRules.httpMappersMustNotDependOnRepositoriesBusesOrServices().check(classes);
        FreezingArchRule.freeze(DomainServiceArchRules.queryHandlersMustNotDependOnRepositories()).check(classes);
    }
}
