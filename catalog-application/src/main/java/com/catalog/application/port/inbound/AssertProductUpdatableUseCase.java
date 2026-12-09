package com.catalog.application.port.inbound;

import com.catalog.application.model.read.AssertProductUpdatableQuery;
import com.catalog.application.model.read.AssertProductUpdatableResult;

public interface AssertProductUpdatableUseCase {

    AssertProductUpdatableResult execute(AssertProductUpdatableQuery query);
}
