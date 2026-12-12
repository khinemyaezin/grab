package com.grab.framework.outbox;

@FunctionalInterface
public interface OutboxActorHeaderSupplier {

    String currentEncodedActor();
}
