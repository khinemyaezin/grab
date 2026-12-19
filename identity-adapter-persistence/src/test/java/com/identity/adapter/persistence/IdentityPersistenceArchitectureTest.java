package com.identity.adapter.persistence;

import com.grab.archunit.PersistenceArchRules;
import org.junit.jupiter.api.Test;

class IdentityPersistenceArchitectureTest {

    @Test
    void identityPersistence_conformsToPersistenceArchitectureRules() {
        PersistenceArchRules.checkAll("com.identity.adapter.persistence");
    }
}
