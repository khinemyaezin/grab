package com.grab.service.contract.event.account;

import com.grab.archunit.ContractArchRules;
import org.junit.jupiter.api.Test;

class AccountEventContractArchitectureTest {

    @Test
    void accountEventContract_conformsToContractArchitectureRules() {
        ContractArchRules.checkAll("com.grab.service.contract.event.account");
    }
}
