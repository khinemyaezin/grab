package com.pricing.application.port.inbound;

import com.pricing.application.model.write.UpsertVariantPricesBatchCommand;
import com.pricing.application.model.write.UpsertVariantPricesBatchResult;

public interface UpsertVariantPricesBatchUseCase {

    UpsertVariantPricesBatchResult execute(UpsertVariantPricesBatchCommand command);
}
