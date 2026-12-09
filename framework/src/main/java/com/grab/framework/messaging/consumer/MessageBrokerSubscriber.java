package com.grab.framework.messaging.consumer;

public interface MessageBrokerSubscriber {

    BrokerSubscription subscribe(BrokerSubscriptionRequest request, BrokerMessageHandler handler);
}
