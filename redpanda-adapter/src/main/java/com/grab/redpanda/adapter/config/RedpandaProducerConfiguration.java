package com.grab.redpanda.adapter.config;

import com.grab.redpanda.adapter.publisher.DefaultProducerRecordFactory;
import com.grab.redpanda.adapter.publisher.KafkaTemplateRedpandaPublisher;
import com.grab.redpanda.adapter.publisher.ProducerRecordFactory;
import com.grab.redpanda.adapter.publisher.RedpandaPublisher;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;

import java.time.Duration;
import java.util.Map;

@Configuration(proxyBeanMethods = false)
@Conditional(RedpandaProducerCondition.class)
public class RedpandaProducerConfiguration {

    @Bean("redpandaStringProducerFactory")
    @ConditionalOnMissingBean(name = "redpandaStringProducerFactory")
    public ProducerFactory<String, String> redpandaStringProducerFactory(RedpandaProperties properties) {
        Map<String, Object> configs = RedpandaKafkaClientPropertiesMapper.stringProducerConfigs(properties);
        return new DefaultKafkaProducerFactory<>(configs);
    }

    @Bean("redpandaKafkaTemplate")
    @ConditionalOnMissingBean(name = "redpandaKafkaTemplate")
    public KafkaTemplate<String, String> redpandaKafkaTemplate(
            @Qualifier("redpandaStringProducerFactory") ProducerFactory<String, String> producerFactory
    ) {
        return new KafkaTemplate<>(producerFactory);
    }

    @Bean
    @ConditionalOnMissingBean(ProducerRecordFactory.class)
    public ProducerRecordFactory redpandaProducerRecordFactory() {
        return new DefaultProducerRecordFactory();
    }

    @Bean
    @ConditionalOnMissingBean(RedpandaPublisher.class)
    public RedpandaPublisher redpandaPublisher(
            @Qualifier("redpandaKafkaTemplate") KafkaTemplate<String, String> kafkaTemplate,
            ProducerRecordFactory recordFactory,
            RedpandaProperties properties
    ) {
        String topic = properties.getTopic();
        RedpandaProperties.ProducerProperties producer = properties.getProducer();
        Duration sendTimeout = producer.getSendTimeout();
        return new KafkaTemplateRedpandaPublisher(kafkaTemplate, recordFactory, topic, sendTimeout);
    }
}
