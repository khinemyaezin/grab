package com.grab.service.contract.http.account;

import com.grab.archunit.ContractArchRules;
import org.junit.jupiter.api.Test;

class AccountHttpContractArchitectureTest {

    @Test
    void accountHttpContract_conformsToContractArchitectureRules() {
        ContractArchRules.checkAll("com.grab.service.contract.http.account");
    }
}
