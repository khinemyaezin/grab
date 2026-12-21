package com.identity.application;

import com.grab.archunit.ApplicationArchRules;
import com.grab.archunit.ArchUnitSupport;
import com.tngtech.archunit.core.domain.JavaClasses;
import org.junit.jupiter.api.Test;

class IdentityApplicationArchitectureTest {

    @Test
    void identityApplication_conformsToApplicationArchitectureRules() {
        ApplicationArchRules.checkAll("com.identity.application");
        JavaClasses classes = ArchUnitSupport.importProductionClasses("com.identity.application");
        ApplicationArchRules.servicesMustNotDependOnOtherUseCases().check(classes);
    }
}
