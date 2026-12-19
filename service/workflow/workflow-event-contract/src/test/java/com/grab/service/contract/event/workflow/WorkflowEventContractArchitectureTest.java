package com.grab.service.contract.event.workflow;

import com.grab.archunit.ContractArchRules;
import org.junit.jupiter.api.Test;

class WorkflowEventContractArchitectureTest {

    @Test
    void conformsToArchitectureRules() {
        ContractArchRules.checkAll("com.grab.service.contract.event.workflow");
    }
}
