package com.grab.service.sellerbff;

import com.grab.archunit.ArchUnitSupport;
import com.grab.archunit.BffArchRules;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.stream.Collectors;

class SellerBffArchitectureTest {

    private static final String PACKAGE = "com.grab.service.sellerbff";

    @Test
    void sellerBffProductionCodeMustNotDependDirectlyOnKafkaOrRedpandaAdapter() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        ArchRule noDirectKafkaOrRedpandaDeps = ArchRuleDefinition.noClasses()
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "org.apache.kafka..",
                        "org.springframework.kafka..",
                        "com.grab.redpanda..",
                        "com.grab.outbox.redpanda.."
                );
        noDirectKafkaOrRedpandaDeps.check(classes);
    }

    @Test
    void portsMustNotDependOnInternalImplementationOrWebFrameworks() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        ArchRule rule = ArchRuleDefinition.noClasses()
                .that().resideInAPackage("com.grab.service.sellerbff.port..")
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "com.grab.service.sellerbff.internal..",
                        "org.springframework.web..",
                        "org.springframework.security..",
                        "jakarta.servlet..",
                        "org.springframework.hateoas.."
                );
        rule.check(classes);
    }

    @Test
    void applicationCommandsAndQueriesMustNotDependOnAdaptersOrWebFrameworks() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        ArchRule rule = ArchRuleDefinition.noClasses()
                .that().resideInAnyPackage(
                        "com.grab.service.sellerbff.internal.command..",
                        "com.grab.service.sellerbff.internal.query.."
                )
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "com.grab.service.sellerbff.internal.adapter..",
                        "org.springframework.web..",
                        "org.springframework.security..",
                        "jakarta.servlet..",
                        "org.springframework.hateoas.."
                );
        rule.check(classes);
    }

    @Test
    void internalConfigMustNotDependOnAdapters() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        ArchRule rule = ArchRuleDefinition.noClasses()
                .that().resideInAPackage("com.grab.service.sellerbff.internal.config..")
                .should().dependOnClassesThat()
                .resideInAPackage("com.grab.service.sellerbff.internal.adapter..");
        rule.check(classes);
    }

    @Test
    void outboundAdaptersMustNotDependOnInboundAdapters() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        ArchRule rule = ArchRuleDefinition.noClasses()
                .that().resideInAPackage("com.grab.service.sellerbff.internal.adapter.outbound..")
                .should().dependOnClassesThat()
                .resideInAPackage("com.grab.service.sellerbff.internal.adapter.inbound..");
        rule.check(classes);
    }

    @Test
    void inboundAdaptersMustNotDependOnOutboundAdaptersOrUseWebClientDirectly() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        ArchRule rule = ArchRuleDefinition.noClasses()
                .that().resideInAPackage("com.grab.service.sellerbff.internal.adapter.inbound..")
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "com.grab.service.sellerbff.internal.adapter.outbound..",
                        "org.springframework.web.reactive.function.client.."
                );
        rule.check(classes);
    }

    @Test
    void controllersMustDelegateThroughInboundServicesInsteadOfOutboundPortsBusesOrOidcClients() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        ArchRule rule = ArchRuleDefinition.noClasses()
                .that().resideInAPackage("com.grab.service.sellerbff.internal.adapter.inbound.rest.controller..")
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "com.grab.service.sellerbff.port.outbound..",
                        "com.grab.service.sellerbff.internal.command..",
                        "com.grab.service.sellerbff.internal.query..",
                        "com.grab.framework.cqrs..",
                        "org.springframework.security.oauth2.client.."
                );
        rule.check(classes);
    }

    @Test
    void bffEnforcesCqrsIsolationNoTransactionalNoDomainLeaksAndRecordDtos() {
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        BffArchRules.commandServiceMustNotDependOnQueryBusOrQueryService().check(classes);
        BffArchRules.queryServiceMustNotDependOnCommandBusOrCommandService().check(classes);
        BffArchRules.noTransactionalOnBffBoundaryTypes().check(classes);
        BffArchRules.noDomainOrPersistenceAdapterDependencies().check(classes);
        BffArchRules.controllersMustNotInjectStoresOrRepositories().check(classes);
        BffArchRules.dtosMustBeRecords().check(classes);
    }

    @Test
    void commandHandlersMustNotOrchestrateMultipleDomainOutboundPorts() {
        Set<String> edgeSessionPorts = Set.of(
                "com.grab.service.sellerbff.port.outbound.SellerSessionRevocationOutboundPort",
                "com.grab.service.sellerbff.port.outbound.SellerOidcProviderOutboundPort"
        );
        JavaClasses classes = ArchUnitSupport.importProductionClasses(PACKAGE);
        ArchRule rule = ArchRuleDefinition.classes()
                .that().resideInAPackage("com.grab.service.sellerbff.internal.command.handler..")
                .and().areTopLevelClasses()
                .should(new ArchCondition<>("inject at most one domain outbound port") {
                    @Override
                    public void check(JavaClass item, ConditionEvents events) {
                        Set<String> domainPorts = item.getFields().stream()
                                .map(field -> field.getRawType().getName())
                                .filter(name -> name.startsWith("com.grab.service.sellerbff.port.outbound."))
                                .filter(name -> !edgeSessionPorts.contains(name))
                                .collect(Collectors.toSet());
                        if (domainPorts.size() > 1) {
                            events.add(SimpleConditionEvent.violated(
                                    item,
                                    item.getSimpleName() + " injects multiple domain outbound ports: " + domainPorts
                                            + " (move multi-context write orchestration into workflow-service)"
                            ));
                        }
                    }
                });
        rule.check(classes);
    }
}
