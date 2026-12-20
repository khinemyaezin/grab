package com.grab.framework;

import com.grab.archunit.PlatformKitArchRules;
import org.junit.jupiter.api.Test;

class FrameworkArchitectureTest {

    @Test
    void conformsToPlatformKitArchitectureRules() {
        PlatformKitArchRules.checkCorePurity("com.grab.framework");
    }
}
