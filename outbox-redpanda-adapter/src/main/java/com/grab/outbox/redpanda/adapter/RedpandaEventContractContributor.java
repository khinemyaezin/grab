package com.grab.outbox.redpanda.adapter;

import java.util.Collection;

@FunctionalInterface
public interface RedpandaEventContractContributor {

    Collection<RedpandaEventContract<?>> contracts();
}
