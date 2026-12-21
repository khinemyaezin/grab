package com.saleschannel.application.model.read;

import com.grab.framework.cqrs.query.Query;
import com.grab.framework.id.Id;

import java.util.Collection;
import java.util.Map;

public record FindDefaultSalesChannelRegionsQuery(Collection<Id> salesChannelIds) implements Query<Map<Id, Id>> {
}
