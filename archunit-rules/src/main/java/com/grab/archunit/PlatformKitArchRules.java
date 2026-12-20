package com.grab.archunit;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;

public final class PlatformKitArchRules {

    private PlatformKitArchRules() {
    }

    public static void checkCorePurity(String basePackage) {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(basePackage);
        ArchRule rule = ArchRuleDefinition.noClasses()
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "org.springframework.web..",
                        "jakarta.persistence..",
                        "org.hibernate..",
                        "org.apache.kafka..",
                        "org.springframework.kafka..",
                        "com.grab.redpanda..",
                        "com.grab.outbox.redpanda..",
                        "software.amazon.awssdk..",
                        "com.grab.service..",
                        "com.identity..",
                        "com.merchant..",
                        "com.customer..",
                        "com.catalog..",
                        "com.inventory..",
                        "com.pricing..",
                        "com.saleschannel..",
                        "com.region..",
                        "com.cart.."
                )
                .allowEmptyShould(true);
        rule.check(classes);
    }

    public static void checkAdapterDecoupling(String basePackage) {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(basePackage);
        ArchRule rule = ArchRuleDefinition.noClasses()
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "com.grab.service..",
                        "com.identity..",
                        "com.merchant..",
                        "com.customer..",
                        "com.catalog..",
                        "com.inventory..",
                        "com.pricing..",
                        "com.saleschannel..",
                        "com.region..",
                        "com.cart.."
                )
                .allowEmptyShould(true);
        rule.check(classes);
    }
}
