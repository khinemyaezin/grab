package com.grab.redpanda.adapter.publisher;

import com.grab.redpanda.adapter.message.RedpandaOutboundMessage;
import org.apache.kafka.clients.producer.ProducerRecord;

public interface ProducerRecordFactory {

    ProducerRecord<String, String> create(String topic, RedpandaOutboundMessage message);
}
