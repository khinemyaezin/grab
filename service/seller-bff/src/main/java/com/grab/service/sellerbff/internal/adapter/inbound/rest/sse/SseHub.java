package com.grab.service.sellerbff.internal.adapter.inbound.rest.sse;

import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;

@Component
@EnableConfigurationProperties(SellerSseProperties.class)
public class SseHub {

    private static final Logger log = Loggers.getLogger(SseHub.class);

    private final SellerSseProperties properties;
    private final Executor executor;
    private final ConcurrentHashMap<SubscriberKey, CopyOnWriteArrayList<SseEmitter>> connections =
            new ConcurrentHashMap<>();

    public SseHub(
            SellerSseProperties properties,
            @Qualifier("sseNotificationExecutor") Executor executor
    ) {
        this.properties = Objects.requireNonNull(properties, "properties is required");
        this.executor = Objects.requireNonNull(executor, "executor is required");
    }

    public SseEmitter open(String platformUserId, String scopeId, String lastEventId) {
        SubscriberKey key = SubscriberKey.of(platformUserId, scopeId);
        Duration emitterTimeout = properties.getEmitterTimeout();
        long timeoutMs = emitterTimeout.toMillis();
        SseEmitter emitter = new SseEmitter(timeoutMs);

        CopyOnWriteArrayList<SseEmitter> list = connections.computeIfAbsent(
                key,
                ignored -> new CopyOnWriteArrayList<>()
        );
        evictIfOverLimit(key, list);
        list.add(emitter);

        emitter.onCompletion(() -> remove(key, emitter));
        emitter.onTimeout(() -> {
            remove(key, emitter);
            emitter.complete();
        });
        emitter.onError(throwable -> remove(key, emitter));

        sendReadyEvent(key, emitter);
        return emitter;
    }

    public void publish(String recipientId, String scopeId, String eventId, String eventName, String payloadJson) {
        if (recipientId == null || recipientId.isBlank() || payloadJson == null || payloadJson.isBlank()) {
            return;
        }
        String normalizedScope = scopeId == null ? "" : scopeId.trim();
        SubscriberKey key = SubscriberKey.of(recipientId, normalizedScope);
        CopyOnWriteArrayList<SseEmitter> emitters = connections.get(key);
        if (emitters == null || emitters.isEmpty()) {
            return;
        }
        String effectiveEventName = eventName == null || eventName.isBlank() ? "notification" : eventName.trim();
        for (SseEmitter emitter : emitters) {
            executor.execute(() -> deliverToEmitter(key, emitter, eventId, effectiveEventName, payloadJson));
        }
    }

    @Scheduled(fixedDelayString = "${seller.ui-events.heartbeat-interval:PT15S}")
    public void sendHeartbeats() {
        if (!properties.isEnabled()) {
            return;
        }
        for (Map.Entry<SubscriberKey, CopyOnWriteArrayList<SseEmitter>> entry : connections.entrySet()) {
            SubscriberKey key = entry.getKey();
            CopyOnWriteArrayList<SseEmitter> emitters = entry.getValue();
            for (SseEmitter emitter : emitters) {
                executor.execute(() -> sendPing(key, emitter));
            }
        }
    }

    public int activeConnectionCount() {
        int total = 0;
        for (List<SseEmitter> list : connections.values()) {
            total += list.size();
        }
        return total;
    }

    private void evictIfOverLimit(SubscriberKey key, CopyOnWriteArrayList<SseEmitter> list) {
        int maxConnections = properties.getMaxConnectionsPerSubscriber();
        while (list.size() >= maxConnections) {
            SseEmitter oldest = list.remove(0);
            try {
                oldest.complete();
            } catch (RuntimeException exception) {
                log.debug("Ignoring error completing evicted SSE emitter for key={}", key, exception);
            }
        }
    }

    private void sendReadyEvent(SubscriberKey key, SseEmitter emitter) {
        String readyEventName = properties.getReadyEventName();
        String producerId = properties.getProducerId();
        String readyPayload = "{\"producerId\":\"" + producerId + "\",\"status\":\"connected\"}";
        try {
            SseEmitter.SseEventBuilder builder = SseEmitter.event();
            builder.name(readyEventName);
            builder.data(readyPayload, MediaType.APPLICATION_JSON);
            emitter.send(builder);
        } catch (IOException | IllegalStateException exception) {
            remove(key, emitter);
        }
    }

    private void deliverToEmitter(
            SubscriberKey key,
            SseEmitter emitter,
            String eventId,
            String eventName,
            String payloadJson
    ) {
        try {
            SseEmitter.SseEventBuilder builder = SseEmitter.event();
            if (eventId != null && !eventId.isBlank()) {
                builder.id(eventId);
            }
            builder.name(eventName);
            builder.data(payloadJson, MediaType.APPLICATION_JSON);
            emitter.send(builder);
        } catch (IOException | IllegalStateException exception) {
            remove(key, emitter);
        }
    }

    private void sendPing(SubscriberKey key, SseEmitter emitter) {
        try {
            SseEmitter.SseEventBuilder builder = SseEmitter.event();
            builder.comment("ping");
            emitter.send(builder);
        } catch (IOException | IllegalStateException exception) {
            remove(key, emitter);
        }
    }

    private void remove(SubscriberKey key, SseEmitter emitter) {
        CopyOnWriteArrayList<SseEmitter> list = connections.get(key);
        if (list == null) {
            return;
        }
        list.remove(emitter);
        if (list.isEmpty()) {
            connections.remove(key, list);
        }
    }

    record SubscriberKey(String platformUserId, String scopeId) {

        static SubscriberKey of(String platformUserId, String scopeId) {
            Objects.requireNonNull(platformUserId, "platformUserId is required");
            String trimmedUser = platformUserId.trim();
            if (trimmedUser.isEmpty()) {
                throw new IllegalArgumentException("platformUserId must not be blank");
            }
            String normalizedScope = scopeId == null ? "" : scopeId.trim();
            return new SubscriberKey(trimmedUser, normalizedScope);
        }
    }
}
