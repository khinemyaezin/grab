package com.grab.service.contract.http.workflow;

import com.grab.archunit.ContractArchRules;
import org.junit.jupiter.api.Test;

class WorkflowHttpContractArchitectureTest {

    @Test
    void conformsToArchitectureRules() {
        ContractArchRules.checkAll("com.grab.service.contract.http.workflow");
    }
}
