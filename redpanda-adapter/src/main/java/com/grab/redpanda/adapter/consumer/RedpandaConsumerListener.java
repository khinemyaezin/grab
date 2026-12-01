package com.grab.redpanda.adapter.consumer;

import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.redpanda.adapter.exception.UnsupportedRedpandaMessageException;
import com.grab.redpanda.adapter.message.RedpandaInboundMessage;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.listener.AcknowledgingMessageListener;
import org.springframework.kafka.support.Acknowledgment;

import java.util.Objects;
import java.util.UUID;

public final class RedpandaConsumerListener implements AcknowledgingMessageListener<String, byte[]> {

    private static final Logger log = Loggers.getLogger(RedpandaConsumerListener.class);

    private final InboundMessageReader messageReader;
    private final RedpandaMessageFilter messageFilter;
    private final RedpandaMessageHandler messageHandler;

    public RedpandaConsumerListener(
            InboundMessageReader messageReader,
            RedpandaMessageFilter messageFilter,
            RedpandaMessageHandler messageHandler
    ) {
        this.messageReader = Objects.requireNonNull(messageReader, "messageReader is required");
        this.messageFilter = Objects.requireNonNull(messageFilter, "messageFilter is required");
        this.messageHandler = Objects.requireNonNull(messageHandler, "messageHandler is required");
    }

    @Override
    public void onMessage(ConsumerRecord<String, byte[]> record, Acknowledgment acknowledgment) {
        Objects.requireNonNull(record, "record is required");
        Objects.requireNonNull(acknowledgment, "acknowledgment is required");

        InboundMessageReader.EnvelopeHeader envelopeHeader = messageReader.readEnvelopeHeader(record);
        UUID messageId = envelopeHeader.messageId();
        String eventType = envelopeHeader.eventType();
        int schemaVersion = envelopeHeader.schemaVersion();

        RedpandaMessageFilter.FilterDecision decision = messageFilter.evaluate(eventType, schemaVersion);
        if (decision == RedpandaMessageFilter.FilterDecision.SKIP) {
            log.debug("Skipping ignored Redpanda message eventType={} messageId={}", eventType, messageId);
            acknowledgment.acknowledge();
            return;
        }
        if (decision == RedpandaMessageFilter.FilterDecision.REJECT) {
            throw new UnsupportedRedpandaMessageException(
                    "Unsupported Redpanda message eventType=" + eventType + " schemaVersion=" + schemaVersion
            );
        }

        RedpandaInboundMessage inboundMessage = messageReader.read(record, envelopeHeader);
        messageHandler.handle(inboundMessage);
        acknowledgment.acknowledge();
    }
}
