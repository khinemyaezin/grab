package com.identity.domain.port.outbound;

import com.grab.framework.id.Id;
import com.identity.domain.aggregate.AccessInvitation;
import com.identity.domain.valueobject.AccessScope;
import com.identity.domain.valueobject.Email;

import java.time.Instant;
import java.util.Optional;

public interface AccessInvitationRepository {
    Optional<AccessInvitation> findById(Id id);

    Optional<AccessInvitation> findByTokenHash(String tokenHash);

    boolean existsPending(Email inviteeEmail, AccessScope scope, Instant now);

    default boolean existsPendingByRoleId(Id roleId) {
        return false;
    }

    default void detachNonPendingByRoleId(Id roleId) {
    }

    AccessInvitation save(AccessInvitation invitation);
}
