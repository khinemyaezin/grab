package com.identity.application;

import com.grab.archunit.ApplicationArchRules;
import org.junit.jupiter.api.Test;

class IdentityApplicationArchitectureTest {

    @Test
    void identityApplication_conformsToApplicationArchitectureRules() {
        ApplicationArchRules.checkAll("com.identity.application");
    }
}
