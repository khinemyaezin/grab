package com.grab.service.workflow;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.RestController;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;

class ServiceArchitectureTest {

    private static final String PACKAGE = "com.grab.service.workflow";

    @Test
    void serviceDoesNotDependOnTheCombinedAppOrWebControllersOutsideHttpAdapters() {
        JavaClasses classes = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages(PACKAGE);
        ArchRule noAppDependencies = noClasses().should().dependOnClassesThat().resideInAPackage("com.grab.app..");
        ArchRule webAnnotationsOnlyInHttpAdapters = noClasses()
                .that().resideOutsideOfPackage("..internal.adapter.inbound.http..")
                .should().dependOnClassesThat()
                .resideInAPackage("org.springframework.web.bind.annotation..");
        noAppDependencies.check(classes);
        webAnnotationsOnlyInHttpAdapters.check(classes);
    }

    @Test
    void messageAndHttpAdaptersUseOnlyTheirOwnGroupBuses() {
        JavaClasses classes = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages(PACKAGE);
        String expectedCommandBus = "workflowCommandBus";
        String expectedQueryBus = "workflowQueryBus";
        for (var javaClass : classes) {
            if (!javaClass.getPackageName().contains("internal.adapter.inbound.http")) {
                continue;
            }
            if (!javaClass.isAnnotatedWith(Component.class)
                    && !javaClass.isAnnotatedWith(RestController.class)) {
                continue;
            }
            for (var constructor : javaClass.reflect().getConstructors()) {
                var parameters = constructor.getParameters();
                for (var parameter : parameters) {
                    if (parameter.getType().equals(CommandBus.class)) {
                        var qualifier = parameter.getAnnotation(Qualifier.class);
                        assertThat(qualifier).isNotNull();
                        assertThat(qualifier.value()).isEqualTo(expectedCommandBus);
                    }
                    if (parameter.getType().equals(QueryBus.class)) {
                        var qualifier = parameter.getAnnotation(Qualifier.class);
                        assertThat(qualifier).isNotNull();
                        assertThat(qualifier.value()).isEqualTo(expectedQueryBus);
                    }
                }
            }
        }
    }
}
