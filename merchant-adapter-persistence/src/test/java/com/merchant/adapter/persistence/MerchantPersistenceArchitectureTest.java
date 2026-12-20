package com.merchant.adapter.persistence;

import com.grab.archunit.PersistenceArchRules;
import org.junit.jupiter.api.Test;

class MerchantPersistenceArchitectureTest {

    @Test
    void merchantPersistence_conformsToPersistenceArchitectureRules() {
        PersistenceArchRules.checkAll("com.merchant.adapter.persistence");
    }
}
