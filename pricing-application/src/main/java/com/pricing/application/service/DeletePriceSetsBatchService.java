package com.pricing.application.service;

import com.grab.framework.id.Id;
import com.pricing.application.model.write.DeletePriceSetCommand;
import com.pricing.application.model.write.DeletePriceSetsBatchCommand;
import com.pricing.application.port.inbound.DeletePriceSetUseCase;
import com.pricing.application.port.inbound.DeletePriceSetsBatchUseCase;

import java.util.List;
import java.util.Objects;

public class DeletePriceSetsBatchService implements DeletePriceSetsBatchUseCase {

    private final DeletePriceSetUseCase deletePriceSetUseCase;

    public DeletePriceSetsBatchService(DeletePriceSetUseCase deletePriceSetUseCase) {
        this.deletePriceSetUseCase = Objects.requireNonNull(deletePriceSetUseCase, "deletePriceSetUseCase");
    }

    @Override
    public void execute(DeletePriceSetsBatchCommand command) {
        List<Id> priceSetIds = command.priceSetIds();
        if (priceSetIds == null) {
            return;
        }
        for (Id priceSetId : priceSetIds) {
            DeletePriceSetCommand singleCommand = new DeletePriceSetCommand(priceSetId);
            deletePriceSetUseCase.execute(singleCommand);
        }
    }
}
