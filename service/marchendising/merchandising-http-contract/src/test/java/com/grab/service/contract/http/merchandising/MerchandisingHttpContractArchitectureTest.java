package com.grab.service.contract.http.merchandising;

import com.grab.archunit.ContractArchRules;
import org.junit.jupiter.api.Test;

class MerchandisingHttpContractArchitectureTest {

    @Test
    void conformsToArchitectureRules() {
        ContractArchRules.checkAll("com.grab.service.contract.http.merchandising");
    }
}
