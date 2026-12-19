package com.grab.security.core;

import com.grab.archunit.PlatformKitArchRules;
import org.junit.jupiter.api.Test;

class SecurityCoreArchitectureTest {

    @Test
    void conformsToPlatformKitArchitectureRules() {
        PlatformKitArchRules.checkCorePurity("com.grab.security.core");
    }
}
