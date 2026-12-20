package com.grab.service.contract.event.channel;

import com.grab.archunit.ContractArchRules;
import org.junit.jupiter.api.Test;

class ChannelEventContractArchitectureTest {

    @Test
    void conformsToArchitectureRules() {
        ContractArchRules.checkAll("com.grab.service.contract.event.channel");
    }
}
