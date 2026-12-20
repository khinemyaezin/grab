package com.grab.archunit;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;

public final class DomainArchRules {

    private DomainArchRules() {
    }

    public static void checkAll(String basePackage) {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(basePackage);
        noFrameworksOrOuterLayers().check(classes);
        noMessagingOrCloudClients().check(classes);
        policiesAndServicesMustNotDependOnOutboundPorts().check(classes);
        eventsMustBeRecords().check(classes);
        domainErrorsMustBeSealedWithRecordSubtypes().check(classes);
        aggregatesMustNotHoldPortOrRepositoryFields().check(classes);
    }

    public static ArchRule noFrameworksOrOuterLayers() {
        return ArchRuleDefinition.noClasses()
                .that().resideInAPackage("..domain..")
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "org.springframework..",
                        "jakarta.persistence..",
                        "org.hibernate..",
                        "com.fasterxml.jackson..",
                        "org.mapstruct..",
                        "org.slf4j..",
                        "lombok.extern..",
                        "..application..",
                        "..adapter..",
                        "com.grab.service.."
                )
                .allowEmptyShould(true);
    }

    public static ArchRule noMessagingOrCloudClients() {
        return ArchRuleDefinition.noClasses()
                .that().resideInAPackage("..domain..")
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "org.apache.kafka..",
                        "org.springframework.kafka..",
                        "com.grab.redpanda..",
                        "com.grab.outbox.redpanda..",
                        "software.amazon.awssdk.."
                )
                .allowEmptyShould(true);
    }

    public static ArchRule policiesAndServicesMustNotDependOnOutboundPorts() {
        return ArchRuleDefinition.noClasses()
                .that().resideInAnyPackage("..domain.policy..", "..domain.service..")
                .should().dependOnClassesThat()
                .resideInAPackage("..domain.port.outbound..")
                .allowEmptyShould(true);
    }

    public static ArchRule eventsMustBeRecords() {
        return ArchRuleDefinition.classes()
                .that().resideInAPackage("..domain.event..")
                .and().areTopLevelClasses()
                .and().areNotInterfaces()
                .and().areNotEnums()
                .should().beRecords()
                .allowEmptyShould(true);
    }

    public static ArchRule domainErrorsMustBeSealedWithRecordSubtypes() {
        ArchCondition<JavaClass> sealedWithRecordSubtypes = new ArchCondition<>(
                "be a sealed interface whose direct subtypes are records"
        ) {
            @Override
            public void check(JavaClass javaClass, ConditionEvents events) {
                boolean isInterface = javaClass.isInterface();
                boolean isSealed = javaClass.reflect().isSealed();
                if (!isInterface || !isSealed) {
                    String name = javaClass.getFullName();
                    String message = name + " must be a sealed interface";
                    events.add(SimpleConditionEvent.violated(javaClass, message));
                    return;
                }
                Class<?>[] permitted = javaClass.reflect().getPermittedSubclasses();
                if (permitted == null) {
                    return;
                }
                for (Class<?> subtype : permitted) {
                    boolean isFinalRecord = subtype.isRecord();
                    boolean isSealedNested = subtype.isInterface() && subtype.isSealed();
                    if (!isFinalRecord && !isSealedNested) {
                        String message = subtype.getName() + " permitted by " + javaClass.getSimpleName()
                                + " must be a record or sealed interface";
                        events.add(SimpleConditionEvent.violated(javaClass, message));
                    }
                }
            }
        };
        return ArchRuleDefinition.classes()
                .that().resideInAPackage("..domain.exception..")
                .and().haveSimpleNameEndingWith("DomainError")
                .should(sealedWithRecordSubtypes)
                .allowEmptyShould(true);
    }

    public static ArchRule aggregatesMustExtendAggregateRootOrEntity() {
        return ArchRuleDefinition.classes()
                .that().resideInAPackage("..domain.aggregate..")
                .and().areTopLevelClasses()
                .and().areNotInterfaces()
                .and().areNotEnums()
                .should().beAssignableTo("com.grab.framework.domain.Entity")
                .allowEmptyShould(true);
    }

    public static ArchRule aggregatesMustNotHoldPortOrRepositoryFields() {
        ArchCondition<JavaClass> noPortFields = new ArchCondition<>(
                "not hold repository or outbound port fields"
        ) {
            @Override
            public void check(JavaClass javaClass, ConditionEvents events) {
                for (JavaField field : javaClass.getAllFields()) {
                    if (field.getModifiers().contains(JavaModifier.STATIC)) {
                        continue;
                    }
                    String typePackage = field.getRawType().getPackageName();
                    String typeName = field.getRawType().getSimpleName();
                    boolean isPort = typePackage.contains(".port.outbound")
                            || typeName.endsWith("Repository")
                            || typeName.endsWith("QueryPort");
                    if (isPort) {
                        String message = javaClass.getFullName() + "." + field.getName()
                                + " holds forbidden port/repository type " + typeName;
                        events.add(SimpleConditionEvent.violated(javaClass, message));
                    }
                }
            }
        };
        return ArchRuleDefinition.classes()
                .that().resideInAPackage("..domain.aggregate..")
                .and().areTopLevelClasses()
                .should(noPortFields)
                .allowEmptyShould(true);
    }
}
