package com.grab.archunit;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;

public final class ApplicationArchRules {

    private static final String TRANSACTIONAL = "org.springframework.transaction.annotation.Transactional";
    private static final String REQUIRE_SCOPE = "com.grab.security.core.scope.RequireScope";
    private static final String PRE_AUTHORIZE = "org.springframework.security.access.prepost.PreAuthorize";

    private ApplicationArchRules() {
    }

    public static void checkAll(String basePackage) {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(basePackage);
        noOuterOrInfrastructureDependencies().check(classes);
        noTransactionalOrSecurityAnnotations().check(classes);
        commandsQueriesResultsAndViewsMustBeRecords().check(classes);
        servicesMustNotDependOnAdaptersOrJpaRepositories().check(classes);
    }

    public static ArchRule noOuterOrInfrastructureDependencies() {
        return ArchRuleDefinition.noClasses()
                .that().resideInAPackage("..application..")
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "..adapter..",
                        "com.grab.service..",
                        "jakarta.persistence..",
                        "org.hibernate..",
                        "org.springframework.web..",
                        "org.springframework.security.core.context..",
                        "org.springframework.data.jpa..",
                        "org.apache.kafka..",
                        "org.springframework.kafka..",
                        "com.grab.redpanda..",
                        "com.grab.outbox.redpanda..",
                        "software.amazon.awssdk.."
                )
                .allowEmptyShould(true);
    }

    public static ArchRule noTransactionalOrSecurityAnnotations() {
        return ArchRuleDefinition.noClasses()
                .that().resideInAPackage("..application..")
                .should().beAnnotatedWith(TRANSACTIONAL)
                .orShould().beAnnotatedWith(REQUIRE_SCOPE)
                .orShould().beAnnotatedWith(PRE_AUTHORIZE)
                .allowEmptyShould(true);
    }

    public static ArchRule noTransactionalOrSecurityMethodAnnotations() {
        return ArchRuleDefinition.noMethods()
                .that().areDeclaredInClassesThat().resideInAPackage("..application..")
                .should().beAnnotatedWith(TRANSACTIONAL)
                .orShould().beAnnotatedWith(REQUIRE_SCOPE)
                .orShould().beAnnotatedWith(PRE_AUTHORIZE)
                .allowEmptyShould(true);
    }

    public static ArchRule commandsQueriesResultsAndViewsMustBeRecords() {
        return ArchRuleDefinition.classes()
                .that().resideInAPackage("..application.model..")
                .and().areTopLevelClasses()
                .and().areNotInterfaces()
                .and().areNotEnums()
                .and().haveSimpleNameEndingWith("Command")
                .or().resideInAPackage("..application.model..")
                .and().areTopLevelClasses()
                .and().areNotInterfaces()
                .and().areNotEnums()
                .and().haveSimpleNameEndingWith("Query")
                .or().resideInAPackage("..application.model..")
                .and().areTopLevelClasses()
                .and().areNotInterfaces()
                .and().areNotEnums()
                .and().haveSimpleNameEndingWith("Result")
                .or().resideInAPackage("..application.model..")
                .and().areTopLevelClasses()
                .and().areNotInterfaces()
                .and().areNotEnums()
                .and().haveSimpleNameEndingWith("View")
                .should().beRecords()
                .allowEmptyShould(true);
    }

    public static ArchRule servicesMustNotDependOnOtherUseCases() {
        ArchCondition<JavaClass> noOtherUseCaseDeps = new ArchCondition<>(
                "not depend on other *UseCase interfaces besides the one it implements"
        ) {
            @Override
            public void check(JavaClass javaClass, ConditionEvents events) {
                for (JavaField field : javaClass.getAllFields()) {
                    String typeName = field.getRawType().getSimpleName();
                    if (typeName.endsWith("UseCase")) {
                        String message = javaClass.getFullName() + "." + field.getName()
                                + " must not inject another use case " + typeName;
                        events.add(SimpleConditionEvent.violated(javaClass, message));
                    }
                }
            }
        };
        return ArchRuleDefinition.classes()
                .that().resideInAPackage("..application.service..")
                .and().areTopLevelClasses()
                .should(noOtherUseCaseDeps)
                .allowEmptyShould(true);
    }

    public static ArchRule servicesMustNotDependOnAdaptersOrJpaRepositories() {
        return ArchRuleDefinition.noClasses()
                .that().resideInAPackage("..application.service..")
                .should().dependOnClassesThat()
                .haveSimpleNameEndingWith("Adapter")
                .orShould().dependOnClassesThat()
                .haveSimpleNameEndingWith("JpaRepository")
                .allowEmptyShould(true);
    }
}
