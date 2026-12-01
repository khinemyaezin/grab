package com.grab.redpanda.adapter.config;

import org.springframework.boot.autoconfigure.condition.ConditionOutcome;
import org.springframework.boot.autoconfigure.condition.SpringBootCondition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.env.Environment;
import org.springframework.core.type.AnnotatedTypeMetadata;

public final class RedpandaConsumerCondition extends SpringBootCondition {

    @Override
    public ConditionOutcome getMatchOutcome(ConditionContext context, AnnotatedTypeMetadata metadata) {
        Environment environment = context.getEnvironment();
        boolean redpandaEnabled = environment.getProperty("redpanda.enabled", Boolean.class, false);
        if (!redpandaEnabled) {
            return ConditionOutcome.noMatch("redpanda.enabled is false");
        }
        boolean consumerEnabled = environment.getProperty("redpanda.consumer.enabled", Boolean.class, true);
        if (!consumerEnabled) {
            return ConditionOutcome.noMatch("redpanda.consumer.enabled is false");
        }
        String groupId = environment.getProperty("redpanda.consumer.group-id", "");
        if (groupId.isBlank()) {
            return ConditionOutcome.noMatch("redpanda.consumer.group-id is blank");
        }
        String topic = environment.getProperty("redpanda.topic", RedpandaProperties.DEFAULT_TOPIC);
        if (topic.isBlank()) {
            return ConditionOutcome.noMatch("redpanda.topic is blank");
        }
        return ConditionOutcome.match("Redpanda consumer enabled for topic=" + topic + " groupId=" + groupId);
    }
}
