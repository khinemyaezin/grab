package com.grab.service.channel;

import com.grab.archunit.ArchUnitSupport;
import com.grab.archunit.DomainServiceArchRules;
import com.grab.service.channel.discovery.internal.config.DiscoveryReadTransactional;
import com.grab.service.channel.discovery.internal.config.DiscoveryTransactional;
import com.grab.service.channel.region.internal.config.RegionReadTransactional;
import com.grab.service.channel.region.internal.config.RegionTransactional;
import com.grab.service.channel.saleschannel.internal.config.SalesChannelReadTransactional;
import com.grab.service.channel.saleschannel.internal.config.SalesChannelTransactional;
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

    private static final String PACKAGE = "com.grab.service.channel";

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
    void inboundWorkflowAndHttpAdapters_constructors_qualifyChannelBuses() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        DomainServiceArchRules.checkInboundAdaptersUseScopedBuses(classes, "channelCommandBus", "channelQueryBus");
    }

    @Test
    void boundaryTypes_annotations_mustNotDeclareTransactional() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        ArchRule rule = DomainServiceArchRules.transactionalProhibitedOnBoundaryTypes(
                SalesChannelTransactional.class.getName(),
                SalesChannelReadTransactional.class.getName(),
                RegionTransactional.class.getName(),
                RegionReadTransactional.class.getName(),
                DiscoveryTransactional.class.getName(),
                DiscoveryReadTransactional.class.getName()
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
                "com.saleschannel.application",
                "com.region.application",
                "com.grab.discovery.application"
        );
        JavaClasses classes = ArchUnitSupport.importProductionClasses(
                PACKAGE,
                "com.saleschannel.application",
                "com.region.application",
                "com.grab.discovery.application"
        );
        rule.check(classes);
    }

    @Test
    void internalConfigAndCrossContextAndHttpBoundaries_mustBeRespected() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        DomainServiceArchRules.noAdaptersOrPortImplementationsInConfig(PACKAGE).check(classes);
        DomainServiceArchRules.sharedInternalConfigMustNotDependOnDomainAdaptersOrOutboundPorts(PACKAGE).check(classes);
        DomainServiceArchRules.checkCrossContextIsolation(classes, PACKAGE, List.of("saleschannel", "region", "discovery"));
        FreezingArchRule.freeze(DomainServiceArchRules.inboundHttpAdaptersMustNotInjectRepositoriesHandlersOrUseCases())
                .check(classes);
        DomainServiceArchRules.httpMappersMustNotDependOnRepositoriesBusesOrServices().check(classes);
        DomainServiceArchRules.queryHandlersMustNotDependOnRepositories().check(classes);
    }
}
