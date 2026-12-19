package com.grab.scheduling.infrastructure;

import com.grab.archunit.PlatformKitArchRules;
import org.junit.jupiter.api.Test;

class SchedulingInfrastructureArchitectureTest {

    @Test
    void conformsToPlatformKitArchitectureRules() {
        PlatformKitArchRules.checkAdapterDecoupling("com.grab.scheduling.infrastructure");
    }
}
