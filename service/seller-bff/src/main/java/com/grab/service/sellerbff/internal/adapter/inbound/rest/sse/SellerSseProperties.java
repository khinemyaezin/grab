package com.grab.service.sellerbff.internal.adapter.inbound.rest.sse;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "seller.ui-events")
public class SellerSseProperties {

    private static final Duration DEFAULT_EMITTER_TIMEOUT = Duration.ofMinutes(5);
    private static final Duration DEFAULT_HEARTBEAT_INTERVAL = Duration.ofSeconds(15);
    private static final int DEFAULT_MAX_CONNECTIONS = 5;
    private static final int DEFAULT_CONCURRENCY = 1;

    private boolean enabled = true;
    private boolean autoSubscribe = true;
    private String topic = "grab.notifications.v1";
    private String groupPrefix = "seller-bff.notifications";
    private int concurrency = DEFAULT_CONCURRENCY;
    private String producerId = "backend";
    private String readyEventName = "ready";
    private Duration emitterTimeout = DEFAULT_EMITTER_TIMEOUT;
    private Duration heartbeatInterval = DEFAULT_HEARTBEAT_INTERVAL;
    private int maxConnectionsPerSubscriber = DEFAULT_MAX_CONNECTIONS;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isAutoSubscribe() {
        return autoSubscribe;
    }

    public void setAutoSubscribe(boolean autoSubscribe) {
        this.autoSubscribe = autoSubscribe;
    }

    public String getTopic() {
        return topic;
    }

    public void setTopic(String topic) {
        if (topic == null || topic.isBlank()) {
            throw new IllegalArgumentException("seller.ui-events.topic must not be blank");
        }
        this.topic = topic.trim();
    }

    public String getGroupPrefix() {
        return groupPrefix;
    }

    public void setGroupPrefix(String groupPrefix) {
        if (groupPrefix == null || groupPrefix.isBlank()) {
            throw new IllegalArgumentException("seller.ui-events.group-prefix must not be blank");
        }
        this.groupPrefix = groupPrefix.trim();
    }

    public int getConcurrency() {
        return concurrency;
    }

    public void setConcurrency(int concurrency) {
        if (concurrency < 1) {
            throw new IllegalArgumentException("seller.ui-events.concurrency must be at least 1");
        }
        this.concurrency = concurrency;
    }

    public String getProducerId() {
        return producerId;
    }

    public void setProducerId(String producerId) {
        if (producerId == null || producerId.isBlank()) {
            this.producerId = "backend";
            return;
        }
        this.producerId = producerId.trim();
    }

    public String getReadyEventName() {
        return readyEventName;
    }

    public void setReadyEventName(String readyEventName) {
        if (readyEventName == null || readyEventName.isBlank()) {
            this.readyEventName = "ready";
            return;
        }
        this.readyEventName = readyEventName.trim();
    }

    public Duration getEmitterTimeout() {
        return emitterTimeout;
    }

    public void setEmitterTimeout(Duration emitterTimeout) {
        if (emitterTimeout == null || emitterTimeout.isZero() || emitterTimeout.isNegative()) {
            throw new IllegalArgumentException("seller.ui-events.emitter-timeout must be positive");
        }
        this.emitterTimeout = emitterTimeout;
    }

    public Duration getHeartbeatInterval() {
        return heartbeatInterval;
    }

    public void setHeartbeatInterval(Duration heartbeatInterval) {
        if (heartbeatInterval == null || heartbeatInterval.isZero() || heartbeatInterval.isNegative()) {
            throw new IllegalArgumentException("seller.ui-events.heartbeat-interval must be positive");
        }
        this.heartbeatInterval = heartbeatInterval;
    }

    public int getMaxConnectionsPerSubscriber() {
        return maxConnectionsPerSubscriber;
    }

    public void setMaxConnectionsPerSubscriber(int maxConnectionsPerSubscriber) {
        if (maxConnectionsPerSubscriber < 1) {
            throw new IllegalArgumentException("seller.ui-events.max-connections-per-subscriber must be at least 1");
        }
        this.maxConnectionsPerSubscriber = maxConnectionsPerSubscriber;
    }
}
