package com.grab.service.account;

import com.grab.archunit.ArchUnitSupport;
import com.grab.archunit.DomainServiceArchRules;
import com.grab.service.account.customer.internal.config.CustomerTransactional;
import com.grab.service.account.identity.internal.config.IdentityTransactional;
import com.grab.service.account.merchant.internal.config.MerchantTransactional;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;
import org.junit.jupiter.api.Test;

import java.util.List;

class ServiceArchitectureTest {

    private static final String PACKAGE = "com.grab.service.account";

    @Test
    void serviceDoesNotDependOnRemovedMonolithOrHateoasAndConfinesWebAnnotations() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        DomainServiceArchRules.webAnnotationsOnlyInInboundHttpAdapters().check(classes);
        DomainServiceArchRules.noHateoasOrRemovedMonolith().check(classes);
    }

    @Test
    void inboundHttpAndEventAdaptersUseOnlyAccountBuses() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        DomainServiceArchRules.checkInboundAdaptersUseScopedBuses(classes, "accountCommandBus", "accountQueryBus");
    }

    @Test
    void scheduledMethodsAreClassifiedAndClusterSingletonClassesHoldExecutor() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        DomainServiceArchRules.scheduledMethodsMustBeClassified().check(classes);
    }

    @Test
    void transactionalProhibitedOnBoundaryTypes() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        ArchRule rule = DomainServiceArchRules.transactionalProhibitedOnBoundaryTypes(
                IdentityTransactional.class.getName(),
                MerchantTransactional.class.getName(),
                CustomerTransactional.class.getName()
        );
        rule.check(classes);
    }

    @Test
    void kafkaAndRedpandaClientsConfinedToSharedRuntimeConfig() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        DomainServiceArchRules.kafkaAndRedpandaConfinedToSharedRuntimeConfig(PACKAGE).check(classes);
    }

    @Test
    void applicationAndCqrsHandlers_mustNotUseScopeAnnotationsOrSecurityContextHolder() {
        ArchRule rule = DomainServiceArchRules.noSecurityContextOrScopeAnnotationsInHandlersAndApplication(
                PACKAGE,
                "com.identity.application",
                "com.merchant.application",
                "com.customer.application"
        );
        JavaClasses classes = ArchUnitSupport.importProductionClasses(
                PACKAGE,
                "com.identity.application",
                "com.merchant.application",
                "com.customer.application"
        );
        rule.check(classes);
    }

    @Test
    void httpAdapters_mustNotDependOnDomainAccessProfilesOrScopeHierarchyGraph() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        ArchRule noManualScopeProfileChecks = ArchRuleDefinition.noClasses()
                .that().resideInAPackage("..adapter.inbound.http..")
                .should().dependOnClassesThat()
                .haveFullyQualifiedName("com.merchant.application.security.MerchantAdminAccessProfile")
                .orShould().dependOnClassesThat()
                .haveFullyQualifiedName("com.grab.security.core.scope.ScopeHierarchyGraph");
        noManualScopeProfileChecks.check(classes);
    }

    @Test
    void internalConfig_mustNotHostAdaptersOrPortImplementations() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        DomainServiceArchRules.noAdaptersOrPortImplementationsInConfig(PACKAGE).check(classes);
        DomainServiceArchRules.sharedInternalConfigMustNotDependOnDomainAdaptersOrOutboundPorts(PACKAGE).check(classes);
    }

    @Test
    void boundedContexts_mustNotImportEachOthersInternalPackages() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        DomainServiceArchRules.checkCrossContextIsolation(classes, PACKAGE, List.of("identity", "merchant", "customer"));
    }

    @Test
    void inboundHttpAdaptersAndMappersAndQueryHandlers_mustRespectLayerBoundaries() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        DomainServiceArchRules.inboundHttpAdaptersMustNotInjectRepositoriesHandlersOrUseCases().check(classes);
        DomainServiceArchRules.httpAdaptersMustNotDependOnSqlException().check(classes);
        DomainServiceArchRules.httpMappersMustNotDependOnRepositoriesBusesOrServices().check(classes);
        DomainServiceArchRules.queryHandlersMustNotDependOnRepositories().check(classes);
    }

    @Test
    void p1s1HttpAdapters_mustNotMixCommandAndQueryBuses() {
        JavaClasses p1s1Adapters = ArchUnitSupport.importProductionClasses(PACKAGE)
                .that(com.tngtech.archunit.base.DescribedPredicate.describe(
                        "P1-S1 identity HTTP adapters",
                        javaClass -> {
                            String name = javaClass.getSimpleName();
                            return name.startsWith("ScimUser")
                                    || name.equals("SellerRegistrationHttpAdapter")
                                    || name.equals("AccountAuthenticationHttpAdapter")
                                    || name.equals("IdentitySelfAccessHttpAdapter")
                                    || name.equals("MerchantStorefrontCommandHttpAdapter")
                                    || name.equals("MerchantStorefrontQueryHttpAdapter");
                        }
                ));
        DomainServiceArchRules.httpAdaptersMustNotMixCommandAndQueryBuses().check(p1s1Adapters);
    }
}
