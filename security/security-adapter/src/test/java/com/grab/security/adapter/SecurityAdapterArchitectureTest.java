package com.grab.security.adapter;

import com.grab.archunit.PlatformKitArchRules;
import org.junit.jupiter.api.Test;

class SecurityAdapterArchitectureTest {

    @Test
    void conformsToPlatformKitArchitectureRules() {
        PlatformKitArchRules.checkAdapterDecoupling("com.grab.security.adapter");
    }
}
