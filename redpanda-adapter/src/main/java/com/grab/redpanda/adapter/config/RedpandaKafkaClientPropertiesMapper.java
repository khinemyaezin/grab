package com.grab.redpanda.adapter.config;

import org.apache.kafka.clients.CommonClientConfigs;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.config.SaslConfigs;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public final class RedpandaKafkaClientPropertiesMapper {

    private RedpandaKafkaClientPropertiesMapper() {
    }

    public static Map<String, Object> stringProducerConfigs(RedpandaProperties properties) {
        Map<String, Object> configs = baseProducerConfigs(properties);
        configs.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        return configs;
    }

    public static Map<String, Object> bytesProducerConfigs(RedpandaProperties properties) {
        Map<String, Object> configs = baseProducerConfigs(properties);
        RedpandaProperties.ProducerProperties producer = properties.getProducer();
        String clientId = producer.getClientId();
        String dltClientId = clientId + "-dlt";
        configs.put(ProducerConfig.CLIENT_ID_CONFIG, dltClientId);
        configs.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, ByteArraySerializer.class);
        return configs;
    }

    public static Map<String, Object> consumerConfigs(RedpandaProperties properties) {
        Objects.requireNonNull(properties, "properties are required");
        RedpandaProperties.ConsumerProperties consumer = properties.getConsumer();
        Map<String, Object> configs = new HashMap<>();
        configs.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, properties.getBootstrapServers());
        configs.put(ConsumerConfig.GROUP_ID_CONFIG, consumer.getGroupId());
        configs.put(ConsumerConfig.CLIENT_ID_CONFIG, consumer.getClientId());
        configs.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, consumer.getAutoOffsetReset());
        configs.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
        configs.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, consumer.getMaxPollRecords());
        configs.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        configs.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ByteArrayDeserializer.class);
        applySecurity(configs, properties.getSecurity());
        return configs;
    }

    private static Map<String, Object> baseProducerConfigs(RedpandaProperties properties) {
        Objects.requireNonNull(properties, "properties are required");
        RedpandaProperties.ProducerProperties producer = properties.getProducer();
        Map<String, Object> configs = new HashMap<>();
        configs.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, properties.getBootstrapServers());
        configs.put(ProducerConfig.CLIENT_ID_CONFIG, producer.getClientId());
        configs.put(ProducerConfig.ACKS_CONFIG, producer.getAcks());
        configs.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, producer.isIdempotence());
        configs.put(ProducerConfig.RETRIES_CONFIG, producer.getRetries());
        Duration deliveryTimeout = producer.getDeliveryTimeout();
        Duration requestTimeout = producer.getRequestTimeout();
        Duration maxBlock = producer.getMaxBlock();
        configs.put(ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG, (int) deliveryTimeout.toMillis());
        configs.put(ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG, (int) requestTimeout.toMillis());
        configs.put(ProducerConfig.MAX_BLOCK_MS_CONFIG, maxBlock.toMillis());
        configs.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        applySecurity(configs, properties.getSecurity());
        return configs;
    }

    private static void applySecurity(Map<String, Object> configs, RedpandaProperties.SecurityProperties security) {
        if (security == null) {
            return;
        }
        String protocol = security.getProtocol();
        if (protocol != null && !protocol.isBlank()) {
            configs.put(CommonClientConfigs.SECURITY_PROTOCOL_CONFIG, protocol);
        }
        String saslMechanism = security.getSaslMechanism();
        if (saslMechanism != null && !saslMechanism.isBlank()) {
            configs.put(SaslConfigs.SASL_MECHANISM, saslMechanism);
        }
        String saslJaasConfig = security.getSaslJaasConfig();
        if (saslJaasConfig != null && !saslJaasConfig.isBlank()) {
            configs.put(SaslConfigs.SASL_JAAS_CONFIG, saslJaasConfig);
        }
    }
}
