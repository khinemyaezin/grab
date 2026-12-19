package com.grab.service.contract.event.merchandising;

import com.grab.archunit.ContractArchRules;
import org.junit.jupiter.api.Test;

class MerchandisingEventContractArchitectureTest {

    @Test
    void conformsToArchitectureRules() {
        ContractArchRules.checkAll("com.grab.service.contract.event.merchandising");
    }
}
