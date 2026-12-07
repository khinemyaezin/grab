package com.catalog.application.port.inbound;

import com.catalog.application.model.write.PublishProductTargetsCommand;
import com.catalog.application.model.write.PublishProductTargetsResult;

public interface PublishProductTargetsUseCase {

    PublishProductTargetsResult execute(PublishProductTargetsCommand command);
}
