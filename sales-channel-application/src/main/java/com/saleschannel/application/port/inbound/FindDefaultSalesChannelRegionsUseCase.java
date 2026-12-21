package com.saleschannel.application.port.inbound;

import com.grab.framework.id.Id;

import java.util.Collection;
import java.util.Map;

public interface FindDefaultSalesChannelRegionsUseCase {
    Map<Id, Id> execute(Collection<Id> salesChannelIds);
}
