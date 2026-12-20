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

public final class ContractArchRules {

    private ContractArchRules() {
    }

    public static void checkAll(String basePackage) {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(basePackage);
        contractsMustBeApiOnly().check(classes);
        topLevelContractsMustBeRecords().check(classes);
    }

    public static ArchRule contractsMustBeApiOnly() {
        return ArchRuleDefinition.noClasses()
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "org.springframework..",
                        "jakarta.persistence..",
                        "org.hibernate..",
                        "jakarta.servlet..",
                        "org.apache.kafka..",
                        "com.grab.redpanda..",
                        "com.grab.outbox..",
                        "com.identity.domain..",
                        "com.merchant.domain..",
                        "com.customer.domain..",
                        "com.catalog.domain..",
                        "com.inventory.domain..",
                        "com.pricing.domain..",
                        "com.saleschannel.domain..",
                        "com.region.domain..",
                        "com.cart.domain..",
                        "..internal.."
                )
                .allowEmptyShould(true);
    }

    public static ArchRule topLevelContractsMustBeRecords() {
        ArchCondition<JavaClass> recordOrStaticNamespace = new ArchCondition<>(
                "be a record or a final static namespace class with no instance fields"
        ) {
            @Override
            public void check(JavaClass javaClass, ConditionEvents events) {
                if (javaClass.isRecord()) {
                    return;
                }
                boolean isFinal = javaClass.getModifiers().contains(JavaModifier.FINAL);
                boolean hasInstanceField = false;
                for (JavaField field : javaClass.getFields()) {
                    if (!field.getModifiers().contains(JavaModifier.STATIC)) {
                        hasInstanceField = true;
                        break;
                    }
                }
                boolean hasInstanceMethod = javaClass.getMethods().stream()
                        .anyMatch(method -> !method.getModifiers().contains(JavaModifier.STATIC));
                if (isFinal && !hasInstanceField && !hasInstanceMethod) {
                    return;
                }
                String message = javaClass.getFullName() + " must be a record (or final static namespace holder)";
                events.add(SimpleConditionEvent.violated(javaClass, message));
            }
        };
        return ArchRuleDefinition.classes()
                .that().areTopLevelClasses()
                .and().areNotInterfaces()
                .and().areNotEnums()
                .should(recordOrStaticNamespace)
                .allowEmptyShould(true);
    }
}
