package com.pricing.application.port.inbound;

import com.pricing.application.model.write.RevertVariantPricesBatchCommand;

public interface RevertVariantPricesBatchUseCase {

    void execute(RevertVariantPricesBatchCommand command);
}
