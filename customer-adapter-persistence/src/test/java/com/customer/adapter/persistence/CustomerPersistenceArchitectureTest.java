package com.customer.adapter.persistence;

import com.grab.archunit.PersistenceArchRules;
import org.junit.jupiter.api.Test;

class CustomerPersistenceArchitectureTest {

    @Test
    void customerPersistence_conformsToPersistenceArchitectureRules() {
        PersistenceArchRules.checkAll("com.customer.adapter.persistence");
    }
}
