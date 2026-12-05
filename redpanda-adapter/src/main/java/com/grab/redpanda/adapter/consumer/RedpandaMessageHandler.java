package com.grab.redpanda.adapter.consumer;

import com.grab.redpanda.adapter.message.RedpandaInboundMessage;

@FunctionalInterface
public interface RedpandaMessageHandler {

    void handle(RedpandaInboundMessage message);
}
