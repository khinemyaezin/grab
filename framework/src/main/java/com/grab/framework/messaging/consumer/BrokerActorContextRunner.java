package com.grab.framework.messaging.consumer;

@FunctionalInterface
public interface BrokerActorContextRunner {

    void runWithActor(String encodedActor, Runnable action);
}
