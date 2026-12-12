package com.grab.authorization.infrastructure.transport;

import com.grab.authorization.infrastructure.security.ActorAuthenticationToken;
import com.grab.framework.messaging.consumer.BrokerActorContextRunner;
import com.grab.framework.messaging.exception.InvalidBrokerMessageException;
import com.grab.framework.security.AuthenticatedActor;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Objects;

public final class SecurityContextMessagingRunner implements BrokerActorContextRunner {

    private final ActorSnapshotCodec codec;

    public SecurityContextMessagingRunner(ActorSnapshotCodec codec) {
        this.codec = Objects.requireNonNull(codec, "codec is required");
    }

    @Override
    public void runWithActor(String encodedActor, Runnable action) {
        Objects.requireNonNull(action, "action is required");
        SecurityContext previous = SecurityContextHolder.getContext();
        SecurityContext next = SecurityContextHolder.createEmptyContext();
        if (encodedActor != null && !encodedActor.isBlank()) {
            AuthenticatedActor actor = decodeActor(encodedActor);
            ActorAuthenticationToken authentication = new ActorAuthenticationToken(actor, null);
            next.setAuthentication(authentication);
        }
        SecurityContextHolder.setContext(next);
        try {
            action.run();
        } finally {
            restore(previous);
        }
    }

    private AuthenticatedActor decodeActor(String encodedActor) {
        try {
            return codec.decode(encodedActor);
        } catch (IllegalArgumentException exception) {
            throw new InvalidBrokerMessageException("Invalid X-Authenticated-Actor header", exception);
        }
    }

    private static void restore(SecurityContext previous) {
        if (previous == null || previous.getAuthentication() == null) {
            SecurityContextHolder.clearContext();
            return;
        }
        SecurityContextHolder.setContext(previous);
    }
}
