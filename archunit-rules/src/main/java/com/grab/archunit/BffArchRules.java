package com.grab.archunit;

import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;

public final class BffArchRules {

    private static final String TRANSACTIONAL = "org.springframework.transaction.annotation.Transactional";

    private BffArchRules() {
    }

    public static ArchRule commandServiceMustNotDependOnQueryBusOrQueryService() {
        return ArchRuleDefinition.noClasses()
                .that().haveSimpleNameEndingWith("CommandService")
                .should().dependOnClassesThat()
                .haveSimpleNameEndingWith("QueryService")
                .orShould().dependOnClassesThat()
                .haveSimpleNameEndingWith("QueryBus")
                .allowEmptyShould(true);
    }

    public static ArchRule queryServiceMustNotDependOnCommandBusOrCommandService() {
        return ArchRuleDefinition.noClasses()
                .that().haveSimpleNameEndingWith("QueryService")
                .should().dependOnClassesThat()
                .haveSimpleNameEndingWith("CommandService")
                .orShould().dependOnClassesThat()
                .haveSimpleNameEndingWith("CommandBus")
                .allowEmptyShould(true);
    }

    public static ArchRule noTransactionalOnBffBoundaryTypes() {
        return ArchRuleDefinition.classes()
                .that().haveSimpleNameEndingWith("Controller")
                .or().haveSimpleNameEndingWith("Service")
                .or().haveSimpleNameEndingWith("Handler")
                .or().haveSimpleNameEndingWith("Mapper")
                .or().haveSimpleNameEndingWith("Assembler")
                .or().haveSimpleNameEndingWith("Policy")
                .should().notBeAnnotatedWith(TRANSACTIONAL)
                .allowEmptyShould(true);
    }

    public static ArchRule noDomainOrPersistenceAdapterDependencies() {
        return ArchRuleDefinition.noClasses()
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "com.identity.domain..",
                        "com.merchant.domain..",
                        "com.customer.domain..",
                        "com.catalog.domain..",
                        "com.inventory.domain..",
                        "com.pricing.domain..",
                        "com.saleschannel.domain..",
                        "com.region.domain..",
                        "com.cart.domain..",
                        "..adapter.persistence.."
                )
                .allowEmptyShould(true);
    }

    public static ArchRule controllersMustNotInjectStoresOrRepositories() {
        return ArchRuleDefinition.noClasses()
                .that().resideInAPackage("..internal.adapter.inbound.rest.controller..")
                .should().dependOnClassesThat()
                .haveSimpleNameEndingWith("Store")
                .orShould().dependOnClassesThat()
                .haveSimpleNameEndingWith("Repository")
                .allowEmptyShould(true);
    }

    public static ArchRule dtosMustBeRecords() {
        return ArchRuleDefinition.classes()
                .that().resideInAPackage("..dto..")
                .and().areTopLevelClasses()
                .and().areNotInterfaces()
                .and().areNotEnums()
                .should().beRecords()
                .allowEmptyShould(true);
    }
}
