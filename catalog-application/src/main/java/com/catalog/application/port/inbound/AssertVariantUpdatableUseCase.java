package com.catalog.application.port.inbound;

import com.catalog.application.model.read.AssertVariantUpdatableQuery;
import com.catalog.application.model.read.AssertVariantUpdatableResult;

public interface AssertVariantUpdatableUseCase {

    AssertVariantUpdatableResult execute(AssertVariantUpdatableQuery query);
}
