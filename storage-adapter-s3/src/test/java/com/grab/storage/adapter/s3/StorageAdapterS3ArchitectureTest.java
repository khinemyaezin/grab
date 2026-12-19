package com.grab.storage.adapter.s3;

import com.grab.archunit.PlatformKitArchRules;
import org.junit.jupiter.api.Test;

class StorageAdapterS3ArchitectureTest {

    @Test
    void conformsToPlatformKitArchitectureRules() {
        PlatformKitArchRules.checkAdapterDecoupling("com.grab.storage.adapter.s3");
    }
}
