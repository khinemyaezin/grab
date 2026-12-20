package com.manifest.adapter.persistence;

import com.grab.archunit.PlatformKitArchRules;
import org.junit.jupiter.api.Test;

class ManifestPersistenceArchitectureTest {

    @Test
    void conformsToPlatformKitArchitectureRules() {
        PlatformKitArchRules.checkAdapterDecoupling("com.manifest.adapter.persistence");
    }
}
