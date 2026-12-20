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

    @Test
    void authServerDomain_mustBeFrameworkFree() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        ArchRule rule = ArchRuleDefinition.noClasses()
                .that().resideInAPackage("..authorizationserver.domain..")
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "org.springframework..",
                        "jakarta.servlet..",
                        "org.hibernate..",
                        "jakarta.persistence..",
                        "com.fasterxml.jackson..",
                        "..authorizationserver.application..",
                        "..authorizationserver.adapter.."
                )
                .allowEmptyShould(true);
        rule.check(classes);
    }

    @Test
    void authServerApplication_mustNotDependOnWebServletJdbcOrAdapters() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        ArchRule rule = ArchRuleDefinition.noClasses()
                .that().resideInAPackage("..authorizationserver.application..")
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "org.springframework.web..",
                        "org.springframework.jdbc..",
                        "org.springframework.security.web..",
                        "jakarta.servlet..",
                        "..authorizationserver.adapter.."
                )
                .allowEmptyShould(true);
        rule.check(classes);
    }

    @Test
    void authServerInboundWebAdapters_mustNotDependOnRepositoriesOrOutboundAdapters() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        ArchRule noIamRepo = ArchRuleDefinition.noClasses()
                .that().resideInAPackage("..authorizationserver.adapter.inbound.web..")
                .should().dependOnClassesThat()
                .haveSimpleNameEndingWith("IamUserRepository")
                .orShould().dependOnClassesThat()
                .haveSimpleNameEndingWith("IamAccessContextRepository")
                .orShould().dependOnClassesThat()
                .resideInAPackage("..authorizationserver.adapter.outbound..")
                .allowEmptyShould(true);
        noIamRepo.check(classes);
    }
}
