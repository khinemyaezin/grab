package com.grab.service.contract.event.workflow.sellableproduct.shared;

public record MediaInput(
        String id,
        String storageKey,
        String contentType,
        Integer rank
) {}
