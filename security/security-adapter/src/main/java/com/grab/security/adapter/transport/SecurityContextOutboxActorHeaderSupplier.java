package com.grab.security.adapter.transport;

import com.grab.security.adapter.security.SecurityContextActorResolver;
import com.grab.framework.outbox.OutboxActorHeaderSupplier;
import com.grab.security.core.AuthenticatedActor;

import java.util.Objects;
import java.util.Optional;

public final class SecurityContextOutboxActorHeaderSupplier implements OutboxActorHeaderSupplier {

    private final ActorSnapshotCodec codec;

    public SecurityContextOutboxActorHeaderSupplier(ActorSnapshotCodec codec) {
        this.codec = Objects.requireNonNull(codec, "codec is required");
    }

    @Override
    public String currentEncodedActor() {
        Optional<AuthenticatedActor> actorOptional = SecurityContextActorResolver.currentActorIncludingUnauthenticated();
        if (actorOptional.isEmpty()) {
            return null;
        }
        AuthenticatedActor actor = actorOptional.get();
        return codec.encode(actor);
    }
}
