package com.grab.redpanda.adapter.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.List;

@ConfigurationProperties(prefix = "redpanda")
public class RedpandaProperties {

    private boolean enabled = false;
    private String topic = "";
    private ProducerProperties producer = new ProducerProperties();
    private ConsumerProperties consumer = new ConsumerProperties();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getTopic() {
        return topic;
    }

    public void setTopic(String topic) {
        if (topic == null) {
            this.topic = "";
            return;
        }
        this.topic = topic.trim();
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

    public String resolvedDeadLetterTopic(String effectiveGroupId) {
        String configuredDeadLetterTopic = consumer.getDeadLetterTopic();
        if (!configuredDeadLetterTopic.isBlank()) {
            return configuredDeadLetterTopic;
        }
        String configuredTopic = requireNonBlank(topic, "Redpanda requires redpanda.topic");
        if (effectiveGroupId == null || effectiveGroupId.isBlank()) {
            return configuredTopic + ".dlt";
        }
        String trimmedGroupId = effectiveGroupId.trim();
        return configuredTopic + "." + trimmedGroupId + ".dlt";
    }

    private static String requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }

    private static Duration requirePositiveDuration(Duration value, String message) {
        if (value == null || value.isNegative() || value.isZero()) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }

    private static Duration requireNonNegativeDuration(Duration value, String message) {
        if (value == null || value.isNegative()) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }

    public static class ProducerProperties {

        private static final Duration DEFAULT_SEND_TIMEOUT = Duration.ofSeconds(10);

        private boolean enabled = true;
        private Duration sendTimeout = DEFAULT_SEND_TIMEOUT;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public Duration getSendTimeout() {
            return sendTimeout;
        }

        public void setSendTimeout(Duration sendTimeout) {
            this.sendTimeout = requirePositiveDuration(sendTimeout, "redpanda.producer.send-timeout must be positive");
        }
    }

    public static class ConsumerProperties {

        private static final int DEFAULT_CONCURRENCY = 1;
        private static final int DEFAULT_RETRY_ATTEMPTS = 3;
        private static final Duration DEFAULT_RETRY_BACKOFF = Duration.ofSeconds(2);
        private static final Duration DEFAULT_REPLAY_WINDOW = Duration.ofDays(7);

        private boolean enabled = true;
        private boolean autoStartup = true;
        private String groupId = "";
        private int concurrency = DEFAULT_CONCURRENCY;
        private int retryAttempts = DEFAULT_RETRY_ATTEMPTS;
        private Duration retryBackoff = DEFAULT_RETRY_BACKOFF;
        private String deadLetterTopic = "";
        private Duration replayWindow = DEFAULT_REPLAY_WINDOW;
        private List<String> subscribedEvents = List.of();
        private List<String> ignoredEvents = List.of();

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

        public int getConcurrency() {
            return concurrency;
        }

        public void setConcurrency(int concurrency) {
            if (concurrency < 1) {
                throw new IllegalArgumentException("redpanda.consumer.concurrency must be at least 1");
            }
            this.concurrency = concurrency;
        }

        public int getRetryAttempts() {
            return retryAttempts;
        }

        public void setRetryAttempts(int retryAttempts) {
            if (retryAttempts < 0) {
                throw new IllegalArgumentException("redpanda.consumer.retry-attempts must not be negative");
            }
            this.retryAttempts = retryAttempts;
        }

        public Duration getRetryBackoff() {
            return retryBackoff;
        }

        public void setRetryBackoff(Duration retryBackoff) {
            this.retryBackoff = requireNonNegativeDuration(
                    retryBackoff,
                    "redpanda.consumer.retry-backoff must not be negative"
            );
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
            this.replayWindow = requireNonNegativeDuration(
                    replayWindow,
                    "redpanda.consumer.replay-window must not be negative"
            );
        }

        public List<String> getSubscribedEvents() {
            return subscribedEvents;
        }

        public void setSubscribedEvents(List<String> subscribedEvents) {
            if (subscribedEvents == null) {
                this.subscribedEvents = List.of();
                return;
            }
            this.subscribedEvents = List.copyOf(subscribedEvents);
        }

        public List<String> getIgnoredEvents() {
            return ignoredEvents;
        }

        public void setIgnoredEvents(List<String> ignoredEvents) {
            if (ignoredEvents == null) {
                this.ignoredEvents = List.of();
                return;
            }
            this.ignoredEvents = List.copyOf(ignoredEvents);
        }
    }
}
