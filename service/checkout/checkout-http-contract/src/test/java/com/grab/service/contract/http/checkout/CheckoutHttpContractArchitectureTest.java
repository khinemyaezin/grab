package com.grab.service.contract.http.checkout;

import com.grab.archunit.ContractArchRules;
import org.junit.jupiter.api.Test;

class CheckoutHttpContractArchitectureTest {

    @Test
    void conformsToArchitectureRules() {
        ContractArchRules.checkAll("com.grab.service.contract.http.checkout");
    }
}
