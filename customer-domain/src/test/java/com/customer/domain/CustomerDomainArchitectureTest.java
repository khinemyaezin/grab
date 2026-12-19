package com.customer.domain;

import com.grab.archunit.DomainArchRules;
import org.junit.jupiter.api.Test;

class CustomerDomainArchitectureTest {

    @Test
    void customerDomain_conformsToDomainArchitectureRules() {
        DomainArchRules.checkAll("com.customer.domain");
    }
}
