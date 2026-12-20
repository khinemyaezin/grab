package com.grab.archunit;

import com.tngtech.archunit.core.domain.JavaAnnotation;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;

import java.util.Optional;

public final class PersistenceArchRules {

    private static final String JPA_QUERY = "org.springframework.data.jpa.repository.Query";
    private static final String JPA_ENTITY = "jakarta.persistence.Entity";

    private PersistenceArchRules() {
    }

    public static void checkAll(String basePackage) {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(basePackage);
        noNativeQueriesInJpaRepositories().check(classes);
        noWebOrMessagingOrServiceDependencies().check(classes);
        jpaEntitiesMustResideInEntityOutboxOrInboxPackages().check(classes);
        queryAdaptersMustNotDependOnDomainAggregates().check(classes);
        noH2DatabaseUsage().check(classes);
    }

    public static ArchRule noNativeQueriesInJpaRepositories() {
        ArchCondition<JavaMethod> noNativeQuery = new ArchCondition<>("not have nativeQuery set to true") {
            @Override
            public void check(JavaMethod method, ConditionEvents events) {
                Optional<JavaAnnotation<JavaMethod>> annotation = method.tryGetAnnotationOfType(JPA_QUERY);
                if (annotation.isEmpty()) {
                    return;
                }
                Object nativeQueryValue = annotation.get().get("nativeQuery").orElse(Boolean.FALSE);
                if (Boolean.TRUE.equals(nativeQueryValue)) {
                    String message = "Method " + method.getFullName() + " uses nativeQuery = true (violates R11)";
                    events.add(SimpleConditionEvent.violated(method, message));
                }
            }
        };
        return ArchRuleDefinition.methods()
                .that().areAnnotatedWith(JPA_QUERY)
                .should(noNativeQuery)
                .allowEmptyShould(true);
    }

    public static ArchRule noWebOrMessagingOrServiceDependencies() {
        return ArchRuleDefinition.noClasses()
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "org.springframework.web..",
                        "org.apache.kafka..",
                        "org.springframework.kafka..",
                        "com.grab.redpanda..",
                        "com.grab.outbox.redpanda..",
                        "com.grab.service.."
                )
                .allowEmptyShould(true);
    }

    public static ArchRule jpaEntitiesMustResideInEntityOutboxOrInboxPackages() {
        return ArchRuleDefinition.classes()
                .that().areAnnotatedWith(JPA_ENTITY)
                .should().resideInAnyPackage("..entity..", "..outbox..", "..inbox..")
                .allowEmptyShould(true);
    }

    public static ArchRule queryAdaptersMustNotDependOnDomainAggregates() {
        return ArchRuleDefinition.noClasses()
                .that().resideInAPackage("..adapter..")
                .and().haveSimpleNameEndingWith("QueryAdapter")
                .should().dependOnClassesThat()
                .resideInAPackage("..domain.aggregate..")
                .allowEmptyShould(true);
    }

    public static ArchRule noH2DatabaseUsage() {
        return ArchRuleDefinition.noClasses()
                .should().dependOnClassesThat()
                .resideInAPackage("org.h2..")
                .allowEmptyShould(true);
    }
}
