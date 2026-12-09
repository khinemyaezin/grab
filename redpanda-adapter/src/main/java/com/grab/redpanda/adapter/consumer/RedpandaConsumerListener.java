package com.grab.redpanda.adapter.consumer;

import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.framework.logger.slf4j.TraceContext;
import com.grab.framework.messaging.consumer.BrokerMessageFilter;
import com.grab.framework.messaging.consumer.BrokerMessageHandler;
import com.grab.framework.messaging.exception.UnsupportedBrokerMessageException;
import com.grab.framework.messaging.message.BrokerInboundMessage;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.listener.AcknowledgingMessageListener;
import org.springframework.kafka.support.Acknowledgment;

import java.util.Objects;
import java.util.UUID;

public final class RedpandaConsumerListener implements AcknowledgingMessageListener<String, byte[]> {

    private static final Logger log = Loggers.getLogger(RedpandaConsumerListener.class);

    private final InboundMessageReader messageReader;
    private final BrokerMessageFilter messageFilter;
    private final BrokerMessageHandler messageHandler;
    private final boolean commitOffsets;

    public RedpandaConsumerListener(
            InboundMessageReader messageReader,
            BrokerMessageFilter messageFilter,
            BrokerMessageHandler messageHandler
    ) {
        this(messageReader, messageFilter, messageHandler, true);
    }

    public RedpandaConsumerListener(
            InboundMessageReader messageReader,
            BrokerMessageFilter messageFilter,
            BrokerMessageHandler messageHandler,
            boolean commitOffsets
    ) {
        this.messageReader = Objects.requireNonNull(messageReader, "messageReader is required");
        this.messageFilter = Objects.requireNonNull(messageFilter, "messageFilter is required");
        this.messageHandler = Objects.requireNonNull(messageHandler, "messageHandler is required");
        this.commitOffsets = commitOffsets;
    }

    @Override
    public void onMessage(ConsumerRecord<String, byte[]> record, Acknowledgment acknowledgment) {
        Objects.requireNonNull(record, "record is required");
        if (commitOffsets) {
            Objects.requireNonNull(acknowledgment, "acknowledgment is required");
        }
        String traceId = messageReader.readTraceId(record);
        Runnable processAction = () -> processRecord(record, acknowledgment);
        if (traceId == null || traceId.isBlank()) {
            processAction.run();
            return;
        }
        TraceContext.run(traceId, processAction);
    }

    private void processRecord(ConsumerRecord<String, byte[]> record, Acknowledgment acknowledgment) {
        InboundMessageReader.EnvelopeHeader envelopeHeader = messageReader.readEnvelopeHeader(record);
        UUID messageId = envelopeHeader.messageId();
        String eventType = envelopeHeader.eventType();
        int schemaVersion = envelopeHeader.schemaVersion();

        BrokerMessageFilter.FilterDecision rawDecision = messageFilter.evaluate(eventType, schemaVersion);
        BrokerMessageFilter.FilterDecision decision = Objects.requireNonNull(
                rawDecision,
                "filter decision is required"
        );
        switch (decision) {
            case SKIP -> {
                log.debug("Skipping ignored Redpanda message eventType={} messageId={}", eventType, messageId);
                acknowledgeIfEnabled(acknowledgment);
            }
            case REJECT -> throw new UnsupportedBrokerMessageException(
                    "Unsupported Redpanda message eventType=" + eventType + " schemaVersion=" + schemaVersion
            );
            case ACCEPT -> {
                BrokerInboundMessage inboundMessage = messageReader.read(record, envelopeHeader);
                messageHandler.handle(inboundMessage);
                acknowledgeIfEnabled(acknowledgment);
            }
        }
    }

    private void acknowledgeIfEnabled(Acknowledgment acknowledgment) {
        if (commitOffsets && acknowledgment != null) {
            acknowledgment.acknowledge();
        }
    }
}
