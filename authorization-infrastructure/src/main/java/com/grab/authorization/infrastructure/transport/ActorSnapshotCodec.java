package com.grab.authorization.infrastructure.transport;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.grab.framework.security.AccessContext;
import com.grab.framework.security.AuthenticatedActor;

import java.io.IOException;
import java.util.Base64;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

public final class ActorSnapshotCodec {

    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    private final ObjectMapper objectMapper;

    public ActorSnapshotCodec() {
        this(createDefaultMapper());
    }

    public ActorSnapshotCodec(ObjectMapper objectMapper) {
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper is required");
    }

    public String encode(AuthenticatedActor actor) {
        Objects.requireNonNull(actor, "actor is required");
        AccessContext accessContext = actor.accessContext();
        ActorSnapshotPayload.AccessContextPayload contextPayload = toAccessContextPayload(accessContext);
        String platformUserId = actor.platformUserId();
        String issuer = actor.issuer();
        String subject = actor.subject();
        String email = actor.email();
        Set<String> roles = actor.roles();
        Set<String> authorities = actor.authorities();
        long authenticationVersion = actor.authenticationVersion();
        ActorSnapshotPayload payload = new ActorSnapshotPayload(
                platformUserId,
                issuer,
                subject,
                email,
                roles,
                authorities,
                contextPayload,
                authenticationVersion
        );
        try {
            byte[] jsonBytes = objectMapper.writeValueAsBytes(payload);
            return ENCODER.encodeToString(jsonBytes);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize authenticated actor snapshot", exception);
        }
    }

    public AuthenticatedActor decode(String encoded) {
        if (encoded == null || encoded.isBlank()) {
            throw new IllegalArgumentException("Encoded actor snapshot must not be blank");
        }
        String trimmed = encoded.trim();
        byte[] jsonBytes;
        try {
            jsonBytes = DECODER.decode(trimmed);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Invalid Base64URL authenticated actor snapshot", exception);
        }
        ActorSnapshotPayload payload;
        try {
            payload = objectMapper.readValue(jsonBytes, ActorSnapshotPayload.class);
        } catch (IOException exception) {
            throw new IllegalArgumentException("Invalid JSON authenticated actor snapshot", exception);
        }
        if (payload == null) {
            throw new IllegalArgumentException("Authenticated actor snapshot payload is empty");
        }
        String rawPlatformUserId = payload.platformUserId();
        String rawIssuer = payload.issuer();
        String rawSubject = payload.subject();
        String rawEmail = payload.email();
        String platformUserId = requireText(rawPlatformUserId, "platformUserId");
        String issuer = requireText(rawIssuer, "issuer");
        String subject = requireText(rawSubject, "subject");
        String email = requireText(rawEmail, "email");
        ActorSnapshotPayload.AccessContextPayload rawContext = payload.accessContext();
        AccessContext accessContext = toAccessContext(rawContext);
        Set<String> rawRoles = payload.roles();
        Set<String> rawAuthorities = payload.authorities();
        Set<String> roles = sanitizeStringSet(rawRoles, "roles");
        Set<String> authorities = sanitizeStringSet(rawAuthorities, "authorities");
        long authenticationVersion = payload.authenticationVersion();
        return new AuthenticatedActor(
                platformUserId,
                issuer,
                subject,
                email,
                roles,
                authorities,
                accessContext,
                authenticationVersion
        );
    }

    private static ActorSnapshotPayload.AccessContextPayload toAccessContextPayload(AccessContext accessContext) {
        if (accessContext == null) {
            return null;
        }
        String assignmentId = accessContext.assignmentId();
        String scopeKey = accessContext.scopeKey();
        String scopeId = accessContext.scopeId();
        return new ActorSnapshotPayload.AccessContextPayload(assignmentId, scopeKey, scopeId);
    }

    private static AccessContext toAccessContext(ActorSnapshotPayload.AccessContextPayload rawContext) {
        if (rawContext == null) {
            return null;
        }
        String assignmentId = trimToNull(rawContext.assignmentId());
        String rawScopeKey = rawContext.scopeKey();
        String rawScopeId = rawContext.scopeId();
        String scopeKey = requireText(rawScopeKey, "accessContext.scopeKey");
        String scopeId = requireText(rawScopeId, "accessContext.scopeId");
        return new AccessContext(assignmentId, scopeKey, scopeId);
    }

    private static Set<String> sanitizeStringSet(Set<String> values, String fieldName) {
        if (values == null || values.isEmpty()) {
            return Set.of();
        }
        Set<String> sanitized = new HashSet<>();
        for (String value : values) {
            if (value == null || value.isBlank()) {
                throw new IllegalArgumentException("Actor snapshot field contains blank entry: " + fieldName);
            }
            String trimmed = value.trim();
            sanitized.add(trimmed);
        }
        return Set.copyOf(sanitized);
    }

    private static String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing required actor snapshot field: " + fieldName);
        }
        return value.trim();
    }

    private static ObjectMapper createDefaultMapper() {
        JsonMapper mapper = JsonMapper.builder().build();
        mapper.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        return mapper;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ActorSnapshotPayload(
            String platformUserId,
            String issuer,
            String subject,
            String email,
            Set<String> roles,
            Set<String> authorities,
            AccessContextPayload accessContext,
            long authenticationVersion
    ) {
        @JsonIgnoreProperties(ignoreUnknown = true)
        private record AccessContextPayload(
                String assignmentId,
                String scopeKey,
                String scopeId
        ) {
        }
    }
}
