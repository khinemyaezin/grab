package com.grab.service.contract.event.checkout;

import com.grab.archunit.ContractArchRules;
import org.junit.jupiter.api.Test;

class CheckoutEventContractArchitectureTest {

    @Test
    void conformsToArchitectureRules() {
        ContractArchRules.checkAll("com.grab.service.contract.event.checkout");
    }
}
