package com.catalog.application.port.inbound;

import com.catalog.application.model.read.AssertProductPublishableQuery;

public interface AssertProductPublishableUseCase {

    void execute(AssertProductPublishableQuery query);
}
