package com.grab.service.merchandising;

import com.grab.archunit.ArchUnitSupport;
import com.grab.archunit.DomainServiceArchRules;
import com.grab.service.merchandising.catalog.internal.config.CatalogReadTransactional;
import com.grab.service.merchandising.catalog.internal.config.CatalogTransactional;
import com.grab.service.merchandising.inventory.internal.config.InventoryReadTransactional;
import com.grab.service.merchandising.inventory.internal.config.InventoryTransactional;
import com.grab.service.merchandising.pricing.internal.config.PricingReadTransactional;
import com.grab.service.merchandising.pricing.internal.config.PricingTransactional;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;
import com.tngtech.archunit.library.freeze.FreezingArchRule;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.MappedSuperclass;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaContext;

import java.util.List;

class ServiceArchitectureTest {

    private static final String PACKAGE = "com.grab.service.merchandising";

    @Test
    void service_productionClasses_noJpaEntitiesOrHateoasOrAppDependencies() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        ArchRuleDefinition.noClasses().should().beAnnotatedWith(Entity.class).check(classes);
        ArchRuleDefinition.noClasses().should().beAnnotatedWith(MappedSuperclass.class).check(classes);
        DomainServiceArchRules.noHateoasOrRemovedMonolith().check(classes);
        DomainServiceArchRules.webAnnotationsOnlyInInboundHttpAdapters().check(classes);
        ArchRuleDefinition.noClasses().that().resideOutsideOfPackage("..internal.config..")
                .should().dependOnClassesThat().areAssignableTo(EntityManager.class).check(classes);
        ArchRuleDefinition.noClasses().that().resideOutsideOfPackage("..internal.config..")
                .should().dependOnClassesThat().areAssignableTo(JpaContext.class).check(classes);
    }

    @Test
    void inboundWorkflowAndHttpAdapters_constructors_qualifyMerchandisingBuses() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        DomainServiceArchRules.checkInboundAdaptersUseScopedBuses(
                classes, "merchandisingCommandBus", "merchandisingQueryBus"
        );
    }

    @Test
    void boundaryTypes_annotations_mustNotDeclareTransactional() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        ArchRule rule = DomainServiceArchRules.transactionalProhibitedOnBoundaryTypes(
                CatalogTransactional.class.getName(),
                CatalogReadTransactional.class.getName(),
                InventoryTransactional.class.getName(),
                InventoryReadTransactional.class.getName(),
                PricingTransactional.class.getName(),
                PricingReadTransactional.class.getName()
        );
        FreezingArchRule.freeze(rule).check(classes);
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
                "com.catalog.application",
                "com.inventory.application",
                "com.pricing.application"
        );
        JavaClasses classes = ArchUnitSupport.importProductionClasses(
                PACKAGE,
                "com.catalog.application",
                "com.inventory.application",
                "com.pricing.application"
        );
        rule.check(classes);
    }

    @Test
    void internalConfigAndCrossContextAndHttpBoundaries_mustBeRespected() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        DomainServiceArchRules.noAdaptersOrPortImplementationsInConfig(PACKAGE).check(classes);
        DomainServiceArchRules.sharedInternalConfigMustNotDependOnDomainAdaptersOrOutboundPorts(PACKAGE).check(classes);
        DomainServiceArchRules.checkCrossContextIsolation(classes, PACKAGE, List.of("catalog", "inventory", "pricing"));
        FreezingArchRule.freeze(DomainServiceArchRules.inboundHttpAdaptersMustNotInjectRepositoriesHandlersOrUseCases())
                .check(classes);
        DomainServiceArchRules.httpMappersMustNotDependOnRepositoriesBusesOrServices().check(classes);
        DomainServiceArchRules.queryHandlersMustNotDependOnRepositories().check(classes);
    }
}
