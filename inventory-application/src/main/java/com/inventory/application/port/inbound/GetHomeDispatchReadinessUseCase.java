package com.inventory.application.port.inbound;

import com.inventory.application.model.read.GetHomeDispatchReadinessQuery;
import com.inventory.application.model.read.HomeDispatchReadinessResult;

import java.util.Optional;

public interface GetHomeDispatchReadinessUseCase {
    Optional<HomeDispatchReadinessResult> execute(GetHomeDispatchReadinessQuery query);
}
