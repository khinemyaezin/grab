package com.grab.framework.messaging.consumer;

import com.grab.framework.messaging.message.BrokerInboundMessage;

@FunctionalInterface
public interface BrokerMessageHandler {

    void handle(BrokerInboundMessage message);
}
