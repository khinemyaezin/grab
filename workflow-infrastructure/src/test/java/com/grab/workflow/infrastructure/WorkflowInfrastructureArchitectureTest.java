package com.grab.workflow.infrastructure;

import com.grab.archunit.PlatformKitArchRules;
import org.junit.jupiter.api.Test;

class WorkflowInfrastructureArchitectureTest {

    @Test
    void conformsToPlatformKitArchitectureRules() {
        PlatformKitArchRules.checkAdapterDecoupling("com.grab.workflow.infrastructure");
    }
}
