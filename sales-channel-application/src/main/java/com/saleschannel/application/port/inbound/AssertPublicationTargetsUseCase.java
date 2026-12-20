package com.saleschannel.application.port.inbound;

import com.saleschannel.application.model.read.AssertPublicationTargetsQuery;

public interface AssertPublicationTargetsUseCase {

    void execute(AssertPublicationTargetsQuery query);
}
