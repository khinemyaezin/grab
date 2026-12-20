package com.catalog.application.port.inbound;

import com.catalog.application.model.write.FinalizeRemovedVariantsCommand;

public interface FinalizeRemovedVariantsUseCase {

    void execute(FinalizeRemovedVariantsCommand command);
}
