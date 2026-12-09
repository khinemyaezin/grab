package com.catalog.application.port.inbound;

import com.catalog.application.model.write.UnpublishProductTargetsCommand;
import com.catalog.application.model.write.UnpublishProductTargetsResult;

public interface UnpublishProductTargetsUseCase {

    UnpublishProductTargetsResult execute(UnpublishProductTargetsCommand command);
}
