package com.grab.framework.messaging.consumer;

public interface BrokerSubscription extends AutoCloseable {

    boolean isActive();

    void unsubscribe();

    @Override
    default void close() {
        unsubscribe();
    }
}
