package com.grab.service.contract.http.channel;

import com.grab.archunit.ContractArchRules;
import org.junit.jupiter.api.Test;

class ChannelHttpContractArchitectureTest {

    @Test
    void conformsToArchitectureRules() {
        ContractArchRules.checkAll("com.grab.service.contract.http.channel");
    }
}
