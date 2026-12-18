package com.grab.service.account;

import com.grab.security.core.scope.RequireScope;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.scheduling.SingletonJobExecutor;
import com.grab.scheduling.infrastructure.ClusterSingletonJob;
import com.grab.scheduling.infrastructure.CompetingWorkerJob;
import com.grab.service.account.customer.internal.config.CustomerTransactional;
import com.grab.service.account.identity.internal.config.IdentityTransactional;
import com.grab.service.account.merchant.internal.config.MerchantTransactional;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RestController;

import java.lang.reflect.Constructor;
import java.lang.reflect.Parameter;

import static org.assertj.core.api.Assertions.assertThat;

class ServiceArchitectureTest {

    private static final String PACKAGE = "com.grab.service.account";

    @Test
    void serviceDoesNotDependOnRemovedMonolithOrHateoasAndConfinesWebAnnotations() {
        JavaClasses classes = importProductionClasses();

        ArchRule webAnnotationsOnlyInHttpAdapters = ArchRuleDefinition.noClasses()
                .that().resideOutsideOfPackage("..internal.adapter.inbound.http..")
                .should().dependOnClassesThat()
                .resideInAPackage("org.springframework.web.bind.annotation..");

        ArchRule noHateoas = ArchRuleDefinition.noClasses()
                .should().dependOnClassesThat()
                .resideInAPackage("org.springframework.hateoas..");

        webAnnotationsOnlyInHttpAdapters.check(classes);
        noHateoas.check(classes);
    }

    @Test
    void inboundHttpAndEventAdaptersUseOnlyAccountBuses() {
        JavaClasses classes = importProductionClasses();
        String expectedCommandBus = "accountCommandBus";
        String expectedQueryBus = "accountQueryBus";

        for (JavaClass javaClass : classes) {
            String packageName = javaClass.getPackageName();
            boolean isHttpAdapter = packageName.contains("internal.adapter.inbound.http");
            boolean isEventAdapter = packageName.contains("internal.adapter.inbound.event");
            if (!isHttpAdapter && !isEventAdapter) {
                continue;
            }
            boolean isComponent = javaClass.isAnnotatedWith(Component.class);
            boolean isRestController = javaClass.isAnnotatedWith(RestController.class);
            if (!isComponent && !isRestController) {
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
    void scheduledMethodsAreClassifiedAndClusterSingletonClassesHoldExecutor() {
        JavaClasses classes = importProductionClasses();

        ArchCondition<JavaMethod> classifiedScheduleCondition = new ArchCondition<>(
                "be annotated with @ClusterSingletonJob or @CompetingWorkerJob") {
            @Override
            public void check(JavaMethod method, ConditionEvents events) {
                boolean hasClusterSingleton = method.isAnnotatedWith(ClusterSingletonJob.class);
                boolean hasCompetingWorker = method.isAnnotatedWith(CompetingWorkerJob.class);
                if (!hasClusterSingleton && !hasCompetingWorker) {
                    String fullName = method.getFullName();
                    String message = "Scheduled method " + fullName
                            + " must be annotated with @ClusterSingletonJob or @CompetingWorkerJob";
                    events.add(SimpleConditionEvent.violated(method, message));
                }
                if (hasClusterSingleton) {
                    JavaClass owner = method.getOwner();
                    boolean holdsExecutor = holdsSingletonJobExecutor(owner);
                    if (!holdsExecutor) {
                        String ownerName = owner.getFullName();
                        String message = "Class " + ownerName
                                + " declares @ClusterSingletonJob and must hold a SingletonJobExecutor";
                        events.add(SimpleConditionEvent.violated(method, message));
                    }
                }
            }
        };

        ArchRule scheduledMethodsRule = ArchRuleDefinition.methods()
                .that().areAnnotatedWith(Scheduled.class)
                .should(classifiedScheduleCondition);

        scheduledMethodsRule.check(classes);
    }

    @Test
    void transactionalProhibitedOnControllersServicesMappersAssemblersAndPolicies() {
        JavaClasses classes = importProductionClasses();

        ArchRule noTransactionalOnBoundaryTypes = ArchRuleDefinition.classes()
                .that().haveSimpleNameEndingWith("Controller")
                .or().haveSimpleNameEndingWith("Service")
                .or().haveSimpleNameEndingWith("Mapper")
                .or().haveSimpleNameEndingWith("Assembler")
                .or().haveSimpleNameEndingWith("Policy")
                .should().notBeAnnotatedWith(Transactional.class)
                .andShould().notBeAnnotatedWith(IdentityTransactional.class)
                .andShould().notBeAnnotatedWith(MerchantTransactional.class)
                .andShould().notBeAnnotatedWith(CustomerTransactional.class);

        noTransactionalOnBoundaryTypes.check(classes);
    }

    @Test
    void kafkaAndRedpandaClientsConfinedToSharedRuntimeConfig() {
        JavaClasses classes = importProductionClasses();

        ArchRule kafkaConfinedToInternalConfig = ArchRuleDefinition.noClasses()
                .that().resideOutsideOfPackage("com.grab.service.account.internal.config..")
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
                "com.identity.application",
                "com.merchant.application",
                "com.customer.application"
        );

        ArchRule noSecurityContextHolder = ArchRuleDefinition.noClasses()
                .that().resideInAnyPackage(
                        "..command.handler..",
                        "..query.handler..",
                        "com.identity.application..",
                        "com.merchant.application..",
                        "com.customer.application.."
                )
                .should().dependOnClassesThat()
                .areAssignableTo(SecurityContextHolder.class);

        ArchRule noScopeMethodAnnotations = ArchRuleDefinition.noMethods()
                .that().areDeclaredInClassesThat().resideInAnyPackage(
                        "..command.handler..",
                        "..query.handler..",
                        "com.identity.application..",
                        "com.merchant.application..",
                        "com.customer.application.."
                )
                .should().beAnnotatedWith(RequireScope.class)
                .orShould().beAnnotatedWith(PreAuthorize.class);

        noSecurityContextHolder.check(classes);
        noScopeMethodAnnotations.check(classes);
    }

    @Test
    void httpAdapters_mustNotDependOnDomainAccessProfilesOrScopeHierarchyGraph() {
        JavaClasses classes = importProductionClasses();

        ArchRule noManualScopeProfileChecks = ArchRuleDefinition.noClasses()
                .that().resideInAPackage("..adapter.inbound.http..")
                .should().dependOnClassesThat()
                .haveFullyQualifiedName("com.merchant.application.security.MerchantAdminAccessProfile")
                .orShould().dependOnClassesThat()
                .haveFullyQualifiedName("com.grab.security.core.scope.ScopeHierarchyGraph");

        noManualScopeProfileChecks.check(classes);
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

    private static boolean holdsSingletonJobExecutor(JavaClass owner) {
        for (JavaField field : owner.getAllFields()) {
            JavaClass rawType = field.getRawType();
            boolean isExecutor = rawType.isEquivalentTo(SingletonJobExecutor.class);
            if (isExecutor) {
                return true;
            }
        }
        return false;
    }
}
