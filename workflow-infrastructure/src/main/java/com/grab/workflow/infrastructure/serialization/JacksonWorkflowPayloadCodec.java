package com.grab.workflow.infrastructure.serialization;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.StreamReadFeature;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectReader;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.util.Objects;

public final class JacksonWorkflowPayloadCodec {

    private final ObjectMapper objectMapper;

    public JacksonWorkflowPayloadCodec() {
        this(defaultObjectMapper());
    }

    public JacksonWorkflowPayloadCodec(ObjectMapper objectMapper) {
        ObjectMapper source = Objects.requireNonNull(objectMapper, "objectMapper");
        ObjectMapper copied = source.copy();
        this.objectMapper = copied.registerModule(new WorkflowPayloadJacksonModule());
    }

    public String writeTyped(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new WorkflowPayloadCodecException("Failed to serialize workflow payload", exception);
        }
    }

    public <T> T readTyped(String json, Class<T> type) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            ObjectReader reader = objectMapper.readerFor(type);
            return reader.readValue(json);
        } catch (JsonProcessingException exception) {
            throw new WorkflowPayloadCodecException("Failed to deserialize workflow payload", exception);
        }
    }

    public <T> T readTyped(String json, TypeReference<T> typeReference) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            ObjectReader reader = objectMapper.readerFor(typeReference);
            return reader.readValue(json);
        } catch (JsonProcessingException exception) {
            throw new WorkflowPayloadCodecException("Failed to deserialize workflow payload", exception);
        }
    }

    public <T> T convert(Object value, Class<T> type) {
        if (value == null) {
            return null;
        }
        return objectMapper.convertValue(value, type);
    }

    private static ObjectMapper defaultObjectMapper() {
        return JsonMapper.builder()
                .addModule(new JavaTimeModule())
                .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .build();
    }
}
