package com.grab.service.checkout;

import com.grab.archunit.ArchUnitSupport;
import com.grab.archunit.DomainServiceArchRules;
import com.grab.service.checkout.cart.internal.config.CartReadTransactional;
import com.grab.service.checkout.cart.internal.config.CartTransactional;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;
import jakarta.persistence.Entity;
import jakarta.persistence.MappedSuperclass;
import org.junit.jupiter.api.Test;

class ServiceArchitectureTest {

    private static final String PACKAGE = "com.grab.service.checkout";

    @Test
    void service_productionClasses_noJpaEntitiesOrHateoasOrAppDependencies() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        ArchRuleDefinition.noClasses().should().beAnnotatedWith(Entity.class).check(classes);
        ArchRuleDefinition.noClasses().should().beAnnotatedWith(MappedSuperclass.class).check(classes);
        DomainServiceArchRules.noHateoasOrRemovedMonolith().check(classes);
        DomainServiceArchRules.webAnnotationsOnlyInInboundHttpAdapters().check(classes);
    }

    @Test
    void inboundAdapters_constructors_qualifyCheckoutBuses() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        DomainServiceArchRules.checkInboundAdaptersUseScopedBuses(classes, "checkoutCommandBus", "checkoutQueryBus");
    }

    @Test
    void boundaryTypes_annotations_mustNotDeclareTransactional() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        ArchRule rule = DomainServiceArchRules.transactionalProhibitedOnBoundaryTypes(
                CartTransactional.class.getName(),
                CartReadTransactional.class.getName()
        );
        rule.check(classes);
    }

    @Test
    void kafkaAndRedpandaClients_packages_confinedToInternalConfig() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        DomainServiceArchRules.kafkaAndRedpandaConfinedToSharedRuntimeConfig(PACKAGE).check(classes);
    }

    @Test
    void applicationAndCqrsHandlers_mustNotUseScopeAnnotationsOrSecurityContextHolder() {
        ArchRule rule = DomainServiceArchRules.noSecurityContextOrScopeAnnotationsInHandlersAndApplication(
                PACKAGE,
                "com.cart.application"
        );
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE, "com.cart.application");
        rule.check(classes);
    }

    @Test
    void internalConfigAndHttpBoundaries_mustBeRespected() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        DomainServiceArchRules.noAdaptersOrPortImplementationsInConfig(PACKAGE).check(classes);
        DomainServiceArchRules.sharedInternalConfigMustNotDependOnDomainAdaptersOrOutboundPorts(PACKAGE).check(classes);
        DomainServiceArchRules.inboundHttpAdaptersMustNotInjectRepositoriesHandlersOrUseCases().check(classes);
        DomainServiceArchRules.httpMappersMustNotDependOnRepositoriesBusesOrServices().check(classes);
        DomainServiceArchRules.queryHandlersMustNotDependOnRepositories().check(classes);
    }
}
