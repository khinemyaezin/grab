package com.pricing.application.port.inbound;

import com.pricing.application.model.write.CreateVariantPriceSetsBatchCommand;
import com.pricing.application.model.write.CreateVariantPriceSetsBatchResult;

public interface CreateVariantPriceSetsBatchUseCase {

    CreateVariantPriceSetsBatchResult execute(CreateVariantPriceSetsBatchCommand command);
}
