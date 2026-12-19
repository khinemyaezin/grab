package com.grab.archunit;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.lang.ArchRule;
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
        return ArchRuleDefinition.classes()
                .that().areTopLevelClasses()
                .and().areNotInterfaces()
                .and().areNotEnums()
                .should().beRecords()
                .allowEmptyShould(true);
    }
}
