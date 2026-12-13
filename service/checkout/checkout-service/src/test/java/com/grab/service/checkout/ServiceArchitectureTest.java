package com.grab.service.checkout;

import com.grab.security.core.scope.RequireScope;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;

class ServiceArchitectureTest {

    private static final String PACKAGE = "com.grab.service.checkout";

    @Test
    void applicationAndCqrsHandlers_mustNotUseScopeAnnotationsOrSecurityContextHolder() {
        ClassFileImporter importer = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS);
        JavaClasses classes = importer.importPackages(PACKAGE, "com.cart.application");

        ArchRule noSecurityContextHolder = ArchRuleDefinition.noClasses()
                .that().resideInAnyPackage(
                        "..command.handler..",
                        "..query.handler..",
                        "com.cart.application.."
                )
                .should().dependOnClassesThat()
                .areAssignableTo(SecurityContextHolder.class);

        ArchRule noScopeMethodAnnotations = ArchRuleDefinition.noMethods()
                .that().areDeclaredInClassesThat().resideInAnyPackage(
                        "..command.handler..",
                        "..query.handler..",
                        "com.cart.application.."
                )
                .should().beAnnotatedWith(RequireScope.class)
                .orShould().beAnnotatedWith(PreAuthorize.class);

        noSecurityContextHolder.check(classes);
        noScopeMethodAnnotations.check(classes);
    }
}
