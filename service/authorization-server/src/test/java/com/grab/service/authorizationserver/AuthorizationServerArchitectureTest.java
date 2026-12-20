package com.grab.service.authorizationserver;

import com.grab.archunit.ArchUnitSupport;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;
import org.junit.jupiter.api.Test;

class AuthorizationServerArchitectureTest {

    private static final String PACKAGE = "com.grab.service.authorizationserver";

    @Test
    void authServer_mustNotDependOnDomainInternalsBffOrKafka() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        ArchRule rule = ArchRuleDefinition.noClasses()
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "com.grab.service.sellerbff..",
                        "com.grab.service.account..",
                        "com.identity.domain..",
                        "com.merchant.domain..",
                        "com.customer.domain..",
                        "..adapter.persistence..",
                        "org.apache.kafka..",
                        "org.springframework.kafka..",
                        "com.grab.redpanda.."
                )
                .allowEmptyShould(true);
        rule.check(classes);
    }

    @Test
    void authServer_mustNotAnnotateControllersOrMappersWithTransactional() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        ArchRule rule = ArchRuleDefinition.classes()
                .that().haveSimpleNameEndingWith("Controller")
                .or().haveSimpleNameEndingWith("Mapper")
                .should().notBeAnnotatedWith("org.springframework.transaction.annotation.Transactional")
                .allowEmptyShould(true);
        rule.check(classes);
    }
}
