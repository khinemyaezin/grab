package com.saleschannel.application;

import com.grab.archunit.ApplicationArchRules;
import org.junit.jupiter.api.Test;

class SalesChannelApplicationArchitectureTest {

    @Test
    void conformsToArchitectureRules() {
        ApplicationArchRules.checkAll("com.saleschannel.application");
    }
}
