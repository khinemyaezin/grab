package com.grab.framework.messaging.publisher;

import com.grab.framework.messaging.message.BrokerOutboundMessage;

public interface MessageBrokerPublisher {

    void publish(BrokerOutboundMessage message);

    void publish(String topic, BrokerOutboundMessage message);
}
