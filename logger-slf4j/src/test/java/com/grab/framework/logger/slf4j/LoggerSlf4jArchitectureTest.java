package com.grab.framework.logger.slf4j;

import com.grab.archunit.PlatformKitArchRules;
import org.junit.jupiter.api.Test;

class LoggerSlf4jArchitectureTest {

    @Test
    void conformsToPlatformKitArchitectureRules() {
        PlatformKitArchRules.checkAdapterDecoupling("com.grab.framework.logger.slf4j");
    }
}
