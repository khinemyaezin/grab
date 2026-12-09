package com.catalog.application.port.inbound;

import com.catalog.application.model.write.RestoreVariantCommand;

public interface RestoreVariantUseCase {

    void execute(RestoreVariantCommand command);
}
