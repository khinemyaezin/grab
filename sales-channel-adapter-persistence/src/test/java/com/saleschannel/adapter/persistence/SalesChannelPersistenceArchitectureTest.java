package com.saleschannel.adapter.persistence;

import com.grab.archunit.PersistenceArchRules;
import org.junit.jupiter.api.Test;

class SalesChannelPersistenceArchitectureTest {

    @Test
    void conformsToArchitectureRules() {
        PersistenceArchRules.checkAll("com.saleschannel.adapter.persistence");
    }
}
