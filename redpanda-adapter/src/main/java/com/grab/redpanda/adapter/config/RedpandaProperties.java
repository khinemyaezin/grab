package com.grab.redpanda.adapter.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties(prefix = "redpanda")
public class RedpandaProperties {

    public static final String DEFAULT_TOPIC = "grab.events.v1";
    public static final String DEFAULT_BOOTSTRAP_SERVERS = "localhost:9092";

    private boolean enabled = false;
    private String bootstrapServers = DEFAULT_BOOTSTRAP_SERVERS;
    private String topic = DEFAULT_TOPIC;
    private ProducerProperties producer = new ProducerProperties();
    private ConsumerProperties consumer = new ConsumerProperties();
    private SecurityProperties security = new SecurityProperties();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getBootstrapServers() {
        return bootstrapServers;
    }

    public void setBootstrapServers(String bootstrapServers) {
        this.bootstrapServers = nonBlankOrDefault(bootstrapServers, DEFAULT_BOOTSTRAP_SERVERS);
    }

    public String getTopic() {
        return topic;
    }

    public void setTopic(String topic) {
        this.topic = nonBlankOrDefault(topic, DEFAULT_TOPIC);
    }

    public ProducerProperties getProducer() {
        return producer;
    }

    public void setProducer(ProducerProperties producer) {
        if (producer == null) {
            this.producer = new ProducerProperties();
            return;
        }
        this.producer = producer;
    }

    public ConsumerProperties getConsumer() {
        return consumer;
    }

    public void setConsumer(ConsumerProperties consumer) {
        if (consumer == null) {
            this.consumer = new ConsumerProperties();
            return;
        }
        this.consumer = consumer;
    }

    public SecurityProperties getSecurity() {
        return security;
    }

    public void setSecurity(SecurityProperties security) {
        if (security == null) {
            this.security = new SecurityProperties();
            return;
        }
        this.security = security;
    }

    public String resolvedDeadLetterTopic() {
        String configuredDeadLetterTopic = consumer.getDeadLetterTopic();
        if (configuredDeadLetterTopic != null && !configuredDeadLetterTopic.isBlank()) {
            return configuredDeadLetterTopic.trim();
        }
        String groupId = consumer.getGroupId();
        if (groupId == null || groupId.isBlank()) {
            return topic + ".dlt";
        }
        return topic + "." + groupId.trim() + ".dlt";
    }

    private static String nonBlankOrDefault(String value, String fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return value.trim();
    }

    private static Duration positiveDurationOrDefault(Duration value, Duration fallback) {
        if (value == null || value.isNegative() || value.isZero()) {
            return fallback;
        }
        return value;
    }

    public static class ProducerProperties {

        private static final String DEFAULT_CLIENT_ID = "grab-events-producer";
        private static final String DEFAULT_ACKS = "all";
        private static final int DEFAULT_RETRIES = 3;
        private static final Duration DEFAULT_SEND_TIMEOUT = Duration.ofSeconds(10);
        private static final Duration DEFAULT_DELIVERY_TIMEOUT = Duration.ofSeconds(30);
        private static final Duration DEFAULT_REQUEST_TIMEOUT = Duration.ofSeconds(10);
        private static final Duration DEFAULT_MAX_BLOCK = Duration.ofSeconds(10);

        private boolean enabled = true;
        private String clientId = DEFAULT_CLIENT_ID;
        private String acks = DEFAULT_ACKS;
        private boolean idempotence = true;
        private int retries = DEFAULT_RETRIES;
        private Duration sendTimeout = DEFAULT_SEND_TIMEOUT;
        private Duration deliveryTimeout = DEFAULT_DELIVERY_TIMEOUT;
        private Duration requestTimeout = DEFAULT_REQUEST_TIMEOUT;
        private Duration maxBlock = DEFAULT_MAX_BLOCK;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getClientId() {
            return clientId;
        }

        public void setClientId(String clientId) {
            this.clientId = nonBlankOrDefault(clientId, DEFAULT_CLIENT_ID);
        }

        public String getAcks() {
            return acks;
        }

        public void setAcks(String acks) {
            this.acks = nonBlankOrDefault(acks, DEFAULT_ACKS);
        }

        public boolean isIdempotence() {
            return idempotence;
        }

        public void setIdempotence(boolean idempotence) {
            this.idempotence = idempotence;
        }

        public int getRetries() {
            return retries;
        }

        public void setRetries(int retries) {
            if (retries < 0) {
                this.retries = DEFAULT_RETRIES;
                return;
            }
            this.retries = retries;
        }

        public Duration getSendTimeout() {
            return sendTimeout;
        }

        public void setSendTimeout(Duration sendTimeout) {
            this.sendTimeout = positiveDurationOrDefault(sendTimeout, DEFAULT_SEND_TIMEOUT);
        }

        public Duration getDeliveryTimeout() {
            return deliveryTimeout;
        }

        public void setDeliveryTimeout(Duration deliveryTimeout) {
            this.deliveryTimeout = positiveDurationOrDefault(deliveryTimeout, DEFAULT_DELIVERY_TIMEOUT);
        }

        public Duration getRequestTimeout() {
            return requestTimeout;
        }

        public void setRequestTimeout(Duration requestTimeout) {
            this.requestTimeout = positiveDurationOrDefault(requestTimeout, DEFAULT_REQUEST_TIMEOUT);
        }

        public Duration getMaxBlock() {
            return maxBlock;
        }

        public void setMaxBlock(Duration maxBlock) {
            this.maxBlock = positiveDurationOrDefault(maxBlock, DEFAULT_MAX_BLOCK);
        }
    }

    public static class ConsumerProperties {

        private static final String DEFAULT_CLIENT_ID = "grab-events-consumer";
        private static final String DEFAULT_OFFSET_RESET = "earliest";
        private static final int DEFAULT_CONCURRENCY = 1;
        private static final int DEFAULT_MAX_POLL_RECORDS = 50;
        private static final int DEFAULT_RETRY_ATTEMPTS = 3;
        private static final Duration DEFAULT_RETRY_BACKOFF = Duration.ofSeconds(2);
        private static final Duration DEFAULT_REPLAY_WINDOW = Duration.ofDays(7);

        private boolean enabled = true;
        private boolean autoStartup = true;
        private String groupId = "";
        private String clientId = DEFAULT_CLIENT_ID;
        private String autoOffsetReset = DEFAULT_OFFSET_RESET;
        private int concurrency = DEFAULT_CONCURRENCY;
        private int maxPollRecords = DEFAULT_MAX_POLL_RECORDS;
        private int retryAttempts = DEFAULT_RETRY_ATTEMPTS;
        private Duration retryBackoff = DEFAULT_RETRY_BACKOFF;
        private String deadLetterTopic = "";
        private Duration replayWindow = DEFAULT_REPLAY_WINDOW;
        private List<String> subscribedEvents = new ArrayList<>();
        private List<String> ignoredEvents = new ArrayList<>();

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public boolean isAutoStartup() {
            return autoStartup;
        }

        public void setAutoStartup(boolean autoStartup) {
            this.autoStartup = autoStartup;
        }

        public String getGroupId() {
            return groupId;
        }

        public void setGroupId(String groupId) {
            if (groupId == null) {
                this.groupId = "";
                return;
            }
            this.groupId = groupId.trim();
        }

        public String getClientId() {
            return clientId;
        }

        public void setClientId(String clientId) {
            this.clientId = nonBlankOrDefault(clientId, DEFAULT_CLIENT_ID);
        }

        public String getAutoOffsetReset() {
            return autoOffsetReset;
        }

        public void setAutoOffsetReset(String autoOffsetReset) {
            this.autoOffsetReset = nonBlankOrDefault(autoOffsetReset, DEFAULT_OFFSET_RESET);
        }

        public int getConcurrency() {
            return concurrency;
        }

        public void setConcurrency(int concurrency) {
            if (concurrency < 1) {
                this.concurrency = DEFAULT_CONCURRENCY;
                return;
            }
            this.concurrency = concurrency;
        }

        public int getMaxPollRecords() {
            return maxPollRecords;
        }

        public void setMaxPollRecords(int maxPollRecords) {
            if (maxPollRecords < 1) {
                this.maxPollRecords = DEFAULT_MAX_POLL_RECORDS;
                return;
            }
            this.maxPollRecords = maxPollRecords;
        }

        public int getRetryAttempts() {
            return retryAttempts;
        }

        public void setRetryAttempts(int retryAttempts) {
            if (retryAttempts < 0) {
                this.retryAttempts = DEFAULT_RETRY_ATTEMPTS;
                return;
            }
            this.retryAttempts = retryAttempts;
        }

        public Duration getRetryBackoff() {
            return retryBackoff;
        }

        public void setRetryBackoff(Duration retryBackoff) {
            this.retryBackoff = positiveDurationOrDefault(retryBackoff, DEFAULT_RETRY_BACKOFF);
        }

        public String getDeadLetterTopic() {
            return deadLetterTopic;
        }

        public void setDeadLetterTopic(String deadLetterTopic) {
            if (deadLetterTopic == null) {
                this.deadLetterTopic = "";
                return;
            }
            this.deadLetterTopic = deadLetterTopic.trim();
        }

        public Duration getReplayWindow() {
            return replayWindow;
        }

        public void setReplayWindow(Duration replayWindow) {
            this.replayWindow = positiveDurationOrDefault(replayWindow, DEFAULT_REPLAY_WINDOW);
        }

        public List<String> getSubscribedEvents() {
            return subscribedEvents;
        }

        public void setSubscribedEvents(List<String> subscribedEvents) {
            if (subscribedEvents == null) {
                this.subscribedEvents = new ArrayList<>();
                return;
            }
            this.subscribedEvents = new ArrayList<>(subscribedEvents);
        }

        public List<String> getIgnoredEvents() {
            return ignoredEvents;
        }

        public void setIgnoredEvents(List<String> ignoredEvents) {
            if (ignoredEvents == null) {
                this.ignoredEvents = new ArrayList<>();
                return;
            }
            this.ignoredEvents = new ArrayList<>(ignoredEvents);
        }
    }

    public static class SecurityProperties {

        private static final String DEFAULT_PROTOCOL = "PLAINTEXT";

        private String protocol = DEFAULT_PROTOCOL;
        private String saslMechanism = "";
        private String saslJaasConfig = "";

        public String getProtocol() {
            return protocol;
        }

        public void setProtocol(String protocol) {
            this.protocol = nonBlankOrDefault(protocol, DEFAULT_PROTOCOL);
        }

        public String getSaslMechanism() {
            return saslMechanism;
        }

        public void setSaslMechanism(String saslMechanism) {
            if (saslMechanism == null) {
                this.saslMechanism = "";
                return;
            }
            this.saslMechanism = saslMechanism.trim();
        }

        public String getSaslJaasConfig() {
            return saslJaasConfig;
        }

        public void setSaslJaasConfig(String saslJaasConfig) {
            if (saslJaasConfig == null) {
                this.saslJaasConfig = "";
                return;
            }
            this.saslJaasConfig = saslJaasConfig.trim();
        }
    }
}
