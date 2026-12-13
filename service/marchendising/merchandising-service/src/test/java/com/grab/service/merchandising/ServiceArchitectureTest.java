package com.grab.service.merchandising;

import com.grab.security.core.scope.RequireScope;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.service.merchandising.catalog.internal.config.CatalogReadTransactional;
import com.grab.service.merchandising.catalog.internal.config.CatalogTransactional;
import com.grab.service.merchandising.inventory.internal.config.InventoryReadTransactional;
import com.grab.service.merchandising.inventory.internal.config.InventoryTransactional;
import com.grab.service.merchandising.pricing.internal.config.PricingReadTransactional;
import com.grab.service.merchandising.pricing.internal.config.PricingTransactional;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.MappedSuperclass;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.jpa.repository.JpaContext;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RestController;

import java.lang.reflect.Constructor;
import java.lang.reflect.Parameter;

import static org.assertj.core.api.Assertions.assertThat;

class ServiceArchitectureTest {

    private static final String PACKAGE = "com.grab.service.merchandising";

    @Test
    void service_productionClasses_noJpaEntitiesOrHateoasOrAppDependencies() {
        JavaClasses classes = importProductionClasses();

        ArchRule noJpaEntitiesInService = ArchRuleDefinition.noClasses()
                .should().beAnnotatedWith(Entity.class);

        ArchRule noMappedSuperclassesInService = ArchRuleDefinition.noClasses()
                .should().beAnnotatedWith(MappedSuperclass.class);

        ArchRule noAppDependencies = ArchRuleDefinition.noClasses()
                .should().dependOnClassesThat()
                .resideInAPackage("com.grab.app..");

        ArchRule noHateoas = ArchRuleDefinition.noClasses()
                .should().dependOnClassesThat()
                .resideInAPackage("org.springframework.hateoas..");

        ArchRule noEntityManagerOutsideConfig = ArchRuleDefinition.noClasses()
                .that().resideOutsideOfPackage("..internal.config..")
                .should().dependOnClassesThat()
                .areAssignableTo(EntityManager.class);

        ArchRule noJpaContextOutsideConfig = ArchRuleDefinition.noClasses()
                .that().resideOutsideOfPackage("..internal.config..")
                .should().dependOnClassesThat()
                .areAssignableTo(JpaContext.class);

        noJpaEntitiesInService.check(classes);
        noMappedSuperclassesInService.check(classes);
        noAppDependencies.check(classes);
        noHateoas.check(classes);
        noEntityManagerOutsideConfig.check(classes);
        noJpaContextOutsideConfig.check(classes);
    }

    @Test
    void inboundWorkflowAndHttpAdapters_constructors_qualifyMerchandisingBuses() {
        JavaClasses classes = importProductionClasses();
        String expectedCommandBus = "merchandisingCommandBus";
        String expectedQueryBus = "merchandisingQueryBus";

        for (JavaClass javaClass : classes) {
            String packageName = javaClass.getPackageName();
            boolean isInboundAdapter = packageName.contains("internal.adapter.inbound.http")
                    || packageName.contains("internal.adapter.inbound.event")
                    || packageName.contains("internal.adapter.inbound.workflow");
            if (!isInboundAdapter) {
                continue;
            }
            boolean isSpringAdapter = javaClass.isAnnotatedWith(Component.class)
                    || javaClass.isAnnotatedWith(RestController.class);
            if (!isSpringAdapter) {
                continue;
            }
            Class<?> reflected = javaClass.reflect();
            Constructor<?>[] constructors = reflected.getConstructors();
            for (Constructor<?> constructor : constructors) {
                verifyBusQualifiers(constructor, expectedCommandBus, expectedQueryBus);
            }
        }
    }

    @Test
    void boundaryTypes_annotations_mustNotDeclareTransactional() {
        JavaClasses classes = importProductionClasses();

        ArchRule noTransactionalOnBoundaryClasses = ArchRuleDefinition.classes()
                .that().haveSimpleNameEndingWith("Controller")
                .or().haveSimpleNameEndingWith("Mapper")
                .or().haveSimpleNameEndingWith("Assembler")
                .or().haveSimpleNameEndingWith("StepHandler")
                .or().haveSimpleNameEndingWith("Policy")
                .should().notBeAnnotatedWith(Transactional.class)
                .andShould().notBeAnnotatedWith(CatalogTransactional.class)
                .andShould().notBeAnnotatedWith(CatalogReadTransactional.class)
                .andShould().notBeAnnotatedWith(PricingTransactional.class)
                .andShould().notBeAnnotatedWith(PricingReadTransactional.class)
                .andShould().notBeAnnotatedWith(InventoryTransactional.class)
                .andShould().notBeAnnotatedWith(InventoryReadTransactional.class);

        ArchRule noTransactionalOnHttpAdapters = ArchRuleDefinition.classes()
                .that().haveSimpleNameEndingWith("HttpAdapter")
                .and().doNotHaveSimpleName("CatalogDiscoveryHttpAdapter")
                .should().notBeAnnotatedWith(Transactional.class)
                .andShould().notBeAnnotatedWith(CatalogTransactional.class)
                .andShould().notBeAnnotatedWith(CatalogReadTransactional.class)
                .andShould().notBeAnnotatedWith(PricingTransactional.class)
                .andShould().notBeAnnotatedWith(PricingReadTransactional.class)
                .andShould().notBeAnnotatedWith(InventoryTransactional.class)
                .andShould().notBeAnnotatedWith(InventoryReadTransactional.class);

        noTransactionalOnBoundaryClasses.check(classes);
        noTransactionalOnHttpAdapters.check(classes);
    }

    @Test
    void kafkaAndRedpandaClients_packages_confinedToInternalConfig() {
        JavaClasses classes = importProductionClasses();

        ArchRule kafkaConfinedToInternalConfig = ArchRuleDefinition.noClasses()
                .that().resideOutsideOfPackage("com.grab.service.merchandising.internal.config..")
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "org.springframework.kafka..",
                        "org.apache.kafka..",
                        "com.grab.redpanda..",
                        "com.grab.outbox.redpanda.."
                );

        kafkaConfinedToInternalConfig.check(classes);
    }

    @Test
    void applicationAndCqrsHandlers_mustNotUseScopeAnnotationsOrSecurityContextHolder() {
        ClassFileImporter importer = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS);
        JavaClasses classes = importer.importPackages(
                PACKAGE,
                "com.catalog.application",
                "com.inventory.application",
                "com.pricing.application"
        );

        ArchRule noSecurityContextHolder = ArchRuleDefinition.noClasses()
                .that().resideInAnyPackage(
                        "..command.handler..",
                        "..query.handler..",
                        "com.catalog.application..",
                        "com.inventory.application..",
                        "com.pricing.application.."
                )
                .should().dependOnClassesThat()
                .areAssignableTo(SecurityContextHolder.class);

        ArchRule noScopeMethodAnnotations = ArchRuleDefinition.noMethods()
                .that().areDeclaredInClassesThat().resideInAnyPackage(
                        "..command.handler..",
                        "..query.handler..",
                        "com.catalog.application..",
                        "com.inventory.application..",
                        "com.pricing.application.."
                )
                .should().beAnnotatedWith(RequireScope.class)
                .orShould().beAnnotatedWith(PreAuthorize.class);

        noSecurityContextHolder.check(classes);
        noScopeMethodAnnotations.check(classes);
    }

    private static JavaClasses importProductionClasses() {
        ClassFileImporter importer = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS);
        return importer.importPackages(PACKAGE);
    }

    private static void verifyBusQualifiers(
            Constructor<?> constructor,
            String expectedCommandBus,
            String expectedQueryBus
    ) {
        Parameter[] parameters = constructor.getParameters();
        for (Parameter parameter : parameters) {
            Class<?> parameterType = parameter.getType();
            if (parameterType.equals(CommandBus.class)) {
                Qualifier qualifier = parameter.getAnnotation(Qualifier.class);
                assertThat(qualifier).isNotNull();
                String value = qualifier.value();
                assertThat(value).isEqualTo(expectedCommandBus);
            }
            if (parameterType.equals(QueryBus.class)) {
                Qualifier qualifier = parameter.getAnnotation(Qualifier.class);
                assertThat(qualifier).isNotNull();
                String value = qualifier.value();
                assertThat(value).isEqualTo(expectedQueryBus);
            }
        }
    }
}
