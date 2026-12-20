package com.pricing.application.port.inbound;

import com.pricing.application.model.write.DeletePriceSetsBatchCommand;

public interface DeletePriceSetsBatchUseCase {

    void execute(DeletePriceSetsBatchCommand command);
}
