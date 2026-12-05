package com.grab.redpanda.adapter.publisher;

import com.grab.redpanda.adapter.message.RedpandaOutboundMessage;

public interface RedpandaPublisher {

    void publish(RedpandaOutboundMessage message);

    void publish(String topic, RedpandaOutboundMessage message);
}
