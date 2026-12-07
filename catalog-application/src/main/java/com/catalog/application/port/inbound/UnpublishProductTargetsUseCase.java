package com.catalog.application.port.inbound;

import com.catalog.application.model.write.UnpublishProductTargetsCommand;

public interface UnpublishProductTargetsUseCase {

    void execute(UnpublishProductTargetsCommand command);
}
