package com.grab.archunit;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;
import com.tngtech.archunit.lang.syntax.elements.ClassesShouldConjunction;

import java.lang.annotation.Annotation;
import java.lang.reflect.Constructor;
import java.lang.reflect.Parameter;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public final class DomainServiceArchRules {

    private static final String TRANSACTIONAL = "org.springframework.transaction.annotation.Transactional";
    private static final String REQUIRE_SCOPE = "com.grab.security.core.scope.RequireScope";
    private static final String PRE_AUTHORIZE = "org.springframework.security.access.prepost.PreAuthorize";
    private static final String SECURITY_CONTEXT_HOLDER = "org.springframework.security.core.context.SecurityContextHolder";
    private static final String COMPONENT = "org.springframework.stereotype.Component";
    private static final String REST_CONTROLLER = "org.springframework.web.bind.annotation.RestController";
    private static final String QUALIFIER = "org.springframework.beans.factory.annotation.Qualifier";
    private static final String SCHEDULED = "org.springframework.scheduling.annotation.Scheduled";
    private static final String CLUSTER_SINGLETON = "com.grab.scheduling.infrastructure.ClusterSingletonJob";
    private static final String COMPETING_WORKER = "com.grab.scheduling.infrastructure.CompetingWorkerJob";
    private static final String SINGLETON_EXECUTOR = "com.grab.framework.scheduling.SingletonJobExecutor";

    private DomainServiceArchRules() {
    }

    public static ArchRule noAdaptersOrPortImplementationsInConfig(String servicePackage) {
        String configPackage = servicePackage + "..internal.config..";
        ArchCondition<JavaClass> notAdapterOrPortImpl = new ArchCondition<>(
                "not be an *Adapter class or implement an application outbound port inside internal.config"
        ) {
            @Override
            public void check(JavaClass javaClass, ConditionEvents events) {
                String simpleName = javaClass.getSimpleName();
                if (simpleName.endsWith("Adapter")) {
                    String message = javaClass.getFullName()
                            + " must not reside in internal.config; move it to {domain}/internal/adapter/outbound/";
                    events.add(SimpleConditionEvent.violated(javaClass, message));
                }
                for (JavaClass rawInterface : javaClass.getAllRawInterfaces()) {
                    String ifacePackage = rawInterface.getPackageName();
                    if (ifacePackage.contains(".application.port.outbound")) {
                        String message = javaClass.getFullName() + " implements outbound port "
                                + rawInterface.getSimpleName()
                                + " inside internal.config; move it to {domain}/internal/adapter/outbound/";
                        events.add(SimpleConditionEvent.violated(javaClass, message));
                    }
                }
            }
        };
        return ArchRuleDefinition.classes()
                .that().resideInAPackage(configPackage)
                .should(notAdapterOrPortImpl)
                .allowEmptyShould(true);
    }

    public static ArchRule sharedInternalConfigMustNotDependOnDomainAdaptersOrOutboundPorts(String servicePackage) {
        String sharedConfig = servicePackage + ".internal.config..";
        return ArchRuleDefinition.noClasses()
                .that().resideInAPackage(sharedConfig)
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        servicePackage + ".*.internal.adapter..",
                        "com.*.application.port.outbound.."
                )
                .allowEmptyShould(true);
    }

    public static void checkCrossContextIsolation(JavaClasses classes, String servicePackage, List<String> contexts) {
        for (String sourceContext : contexts) {
            String sourcePackage = servicePackage + "." + sourceContext + ".internal..";
            for (String targetContext : contexts) {
                if (sourceContext.equals(targetContext)) {
                    continue;
                }
                String targetPackage = servicePackage + "." + targetContext + ".internal..";
                ArchRule rule = ArchRuleDefinition.noClasses()
                        .that().resideInAPackage(sourcePackage)
                        .should().dependOnClassesThat()
                        .resideInAPackage(targetPackage)
                        .allowEmptyShould(true);
                rule.check(classes);
            }
        }
    }

    public static ArchRule inboundHttpAdaptersMustNotInjectRepositoriesHandlersOrUseCases() {
        return ArchRuleDefinition.noClasses()
                .that().resideInAPackage("..internal.adapter.inbound.http..")
                .and().areAnnotatedWith(REST_CONTROLLER)
                .should().dependOnClassesThat()
                .haveSimpleNameEndingWith("Repository")
                .orShould().dependOnClassesThat()
                .haveSimpleNameEndingWith("JpaRepository")
                .orShould().dependOnClassesThat()
                .haveSimpleNameEndingWith("UseCase")
                .orShould().dependOnClassesThat()
                .haveSimpleNameEndingWith("CommandHandler")
                .orShould().dependOnClassesThat()
                .haveSimpleNameEndingWith("QueryHandler")
                .orShould().dependOnClassesThat()
                .haveFullyQualifiedName("jakarta.persistence.EntityManager")
                .allowEmptyShould(true);
    }

    public static ArchRule webAnnotationsOnlyInInboundHttpAdapters() {
        return ArchRuleDefinition.noClasses()
                .that().resideOutsideOfPackage("..internal.adapter.inbound.http..")
                .should().dependOnClassesThat()
                .resideInAPackage("org.springframework.web.bind.annotation..")
                .allowEmptyShould(true);
    }

    public static ArchRule noHateoasOrRemovedMonolith() {
        return ArchRuleDefinition.noClasses()
                .should().dependOnClassesThat()
                .resideInAnyPackage("org.springframework.hateoas..", "com.grab.app..", "com.grab.store..")
                .allowEmptyShould(true);
    }

    public static ArchRule kafkaAndRedpandaConfinedToSharedRuntimeConfig(String servicePackage) {
        String sharedConfig = servicePackage + ".internal.config..";
        return ArchRuleDefinition.noClasses()
                .that().resideOutsideOfPackage(sharedConfig)
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "org.springframework.kafka..",
                        "org.apache.kafka..",
                        "com.grab.redpanda..",
                        "com.grab.outbox.redpanda.."
                )
                .allowEmptyShould(true);
    }

    public static ArchRule transactionalProhibitedOnBoundaryTypes(String... additionalTransactionalAnnotations) {
        ClassesShouldConjunction conjunction = ArchRuleDefinition.classes()
                .that().haveSimpleNameEndingWith("Controller")
                .or().haveSimpleNameEndingWith("HttpAdapter")
                .or().haveSimpleNameEndingWith("Service")
                .or().haveSimpleNameEndingWith("Mapper")
                .or().haveSimpleNameEndingWith("Assembler")
                .or().haveSimpleNameEndingWith("Policy")
                .or().haveSimpleNameEndingWith("StepHandler")
                .should().notBeAnnotatedWith(TRANSACTIONAL);
        for (String annotation : additionalTransactionalAnnotations) {
            conjunction = conjunction.andShould().notBeAnnotatedWith(annotation);
        }
        return conjunction.allowEmptyShould(true);
    }

    public static ArchRule noSecurityContextOrScopeAnnotationsInHandlersAndApplication(String... packages) {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(packages);
        ArchRule noSecurityContext = ArchRuleDefinition.noClasses()
                .that().resideInAnyPackage("..command.handler..", "..query.handler..", "..application..")
                .should().dependOnClassesThat()
                .haveFullyQualifiedName(SECURITY_CONTEXT_HOLDER)
                .allowEmptyShould(true);
        ArchRule noScopeMethodAnnotations = ArchRuleDefinition.noMethods()
                .that().areDeclaredInClassesThat()
                .resideInAnyPackage("..command.handler..", "..query.handler..", "..application..")
                .should().beAnnotatedWith(REQUIRE_SCOPE)
                .orShould().beAnnotatedWith(PRE_AUTHORIZE)
                .allowEmptyShould(true);
        noSecurityContext.check(classes);
        return noScopeMethodAnnotations;
    }

    public static ArchRule scheduledMethodsMustBeClassified() {
        ArchCondition<JavaMethod> classified = new ArchCondition<>(
                "be annotated with @ClusterSingletonJob or @CompetingWorkerJob"
        ) {
            @Override
            public void check(JavaMethod method, ConditionEvents events) {
                boolean hasClusterSingleton = method.isAnnotatedWith(CLUSTER_SINGLETON);
                boolean hasCompetingWorker = method.isAnnotatedWith(COMPETING_WORKER);
                if (!hasClusterSingleton && !hasCompetingWorker) {
                    String message = "Scheduled method " + method.getFullName()
                            + " must be annotated with @ClusterSingletonJob or @CompetingWorkerJob";
                    events.add(SimpleConditionEvent.violated(method, message));
                }
                if (hasClusterSingleton && !holdsSingletonExecutor(method.getOwner())) {
                    String message = "Class " + method.getOwner().getFullName()
                            + " declares @ClusterSingletonJob and must hold a SingletonJobExecutor";
                    events.add(SimpleConditionEvent.violated(method, message));
                }
            }
        };
        return ArchRuleDefinition.methods()
                .that().areAnnotatedWith(SCHEDULED)
                .should(classified)
                .allowEmptyShould(true);
    }

    public static void checkInboundAdaptersUseScopedBuses(
            JavaClasses classes,
            String expectedCommandBus,
            String expectedQueryBus
    ) {
        for (JavaClass javaClass : classes) {
            String packageName = javaClass.getPackageName();
            boolean isInbound = packageName.contains("internal.adapter.inbound.http")
                    || packageName.contains("internal.adapter.inbound.event")
                    || packageName.contains("internal.adapter.inbound.workflow")
                    || packageName.contains("internal.adapter.inbound.scheduling");
            if (!isInbound) {
                continue;
            }
            boolean isSpringBean = javaClass.isAnnotatedWith(COMPONENT)
                    || javaClass.isAnnotatedWith(REST_CONTROLLER);
            if (!isSpringBean) {
                continue;
            }
            Class<?> reflected = javaClass.reflect();
            for (Constructor<?> constructor : reflected.getConstructors()) {
                verifyBusQualifiers(constructor, expectedCommandBus, expectedQueryBus);
            }
        }
    }

    public static ArchRule queryHandlersMustNotDependOnRepositories() {
        return ArchRuleDefinition.noClasses()
                .that().resideInAPackage("..query.handler..")
                .should().dependOnClassesThat()
                .haveSimpleNameEndingWith("Repository")
                .allowEmptyShould(true);
    }

    public static ArchRule httpAdaptersMustNotDependOnSqlException() {
        return ArchRuleDefinition.noClasses()
                .that().resideInAPackage("..internal.adapter.inbound.http..")
                .should().dependOnClassesThat()
                .haveFullyQualifiedName("java.sql.SQLException")
                .allowEmptyShould(true);
    }

    public static ArchRule httpAdaptersMustNotMixCommandAndQueryBuses() {
        ArchCondition<JavaClass> singleBusKind = new ArchCondition<>(
                "not inject both CommandBus and QueryBus"
        ) {
            @Override
            public void check(JavaClass javaClass, ConditionEvents events) {
                boolean hasCommandBus = false;
                boolean hasQueryBus = false;
                for (JavaField field : javaClass.getAllFields()) {
                    String typeName = field.getRawType().getSimpleName();
                    if ("CommandBus".equals(typeName)) {
                        hasCommandBus = true;
                    }
                    if ("QueryBus".equals(typeName)) {
                        hasQueryBus = true;
                    }
                }
                if (hasCommandBus && hasQueryBus) {
                    String message = javaClass.getFullName()
                            + " must not mix CommandBus and QueryBus; split into command and query HTTP adapters";
                    events.add(SimpleConditionEvent.violated(javaClass, message));
                }
            }
        };
        return ArchRuleDefinition.classes()
                .that().resideInAPackage("..internal.adapter.inbound.http..")
                .and().areAnnotatedWith(REST_CONTROLLER)
                .should(singleBusKind)
                .allowEmptyShould(true);
    }

    public static ArchRule httpMappersMustNotDependOnRepositoriesBusesOrServices() {
        return ArchRuleDefinition.noClasses()
                .that().resideInAPackage("..internal.adapter.inbound.http.mapper..")
                .should().dependOnClassesThat()
                .haveSimpleNameEndingWith("Repository")
                .orShould().dependOnClassesThat()
                .haveSimpleNameEndingWith("CommandBus")
                .orShould().dependOnClassesThat()
                .haveSimpleNameEndingWith("QueryBus")
                .orShould().dependOnClassesThat()
                .haveSimpleNameEndingWith("Service")
                .allowEmptyShould(true);
    }

    private static boolean holdsSingletonExecutor(JavaClass owner) {
        for (JavaField field : owner.getAllFields()) {
            String rawTypeName = field.getRawType().getFullName();
            if (SINGLETON_EXECUTOR.equals(rawTypeName)) {
                return true;
            }
        }
        return false;
    }

    private static void verifyBusQualifiers(
            Constructor<?> constructor,
            String expectedCommandBus,
            String expectedQueryBus
    ) {
        for (Parameter parameter : constructor.getParameters()) {
            String typeName = parameter.getType().getName();
            if ("com.grab.framework.cqrs.command.CommandBus".equals(typeName)) {
                String value = qualifierValue(parameter);
                assertThat(value).isEqualTo(expectedCommandBus);
            }
            if ("com.grab.framework.cqrs.query.QueryBus".equals(typeName)) {
                String value = qualifierValue(parameter);
                assertThat(value).isEqualTo(expectedQueryBus);
            }
        }
    }

    private static String qualifierValue(Parameter parameter) {
        for (Annotation annotation : parameter.getAnnotations()) {
            if (QUALIFIER.equals(annotation.annotationType().getName())) {
                try {
                    Object value = annotation.annotationType().getMethod("value").invoke(annotation);
                    return value == null ? null : value.toString();
                } catch (ReflectiveOperationException ex) {
                    throw new IllegalStateException("Failed to read @Qualifier value", ex);
                }
            }
        }
        return null;
    }
}
