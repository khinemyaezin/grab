package com.catalog.application.port.inbound;

import com.catalog.application.model.write.RestoreProductSnapshotCommand;

public interface RestoreProductSnapshotUseCase {

    void execute(RestoreProductSnapshotCommand command);
}
