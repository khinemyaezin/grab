package com.grab.service.contract.event.workflow.sellableproduct.shared;

public record PriceRuleInput(
        String attribute,
        String value,
        String operator,
        Integer priority
) {}
