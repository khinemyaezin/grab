package com.grab.redpanda.adapter.config;

import org.springframework.boot.autoconfigure.condition.ConditionOutcome;
import org.springframework.boot.autoconfigure.condition.SpringBootCondition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.env.Environment;
import org.springframework.core.type.AnnotatedTypeMetadata;

public final class RedpandaProducerCondition extends SpringBootCondition {

    @Override
    public ConditionOutcome getMatchOutcome(ConditionContext context, AnnotatedTypeMetadata metadata) {
        Environment environment = context.getEnvironment();
        boolean redpandaEnabled = environment.getProperty("redpanda.enabled", Boolean.class, false);
        if (!redpandaEnabled) {
            return ConditionOutcome.noMatch("redpanda.enabled is false");
        }
        boolean producerEnabled = environment.getProperty("redpanda.producer.enabled", Boolean.class, true);
        if (!producerEnabled) {
            return ConditionOutcome.noMatch("redpanda.producer.enabled is false");
        }
        String topic = environment.getProperty("redpanda.topic", RedpandaProperties.DEFAULT_TOPIC);
        if (topic.isBlank()) {
            return ConditionOutcome.noMatch("redpanda.topic is blank");
        }
        return ConditionOutcome.match("Redpanda producer enabled for topic=" + topic);
    }
}
