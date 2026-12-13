package com.grab.security.core.role;

public interface RoleDeclarationPublicationPort {
    PublicationResult enqueue(RoleDeclaration declaration);

    enum PublicationResult {
        ENQUEUED,
        NOT_DUE,
        SUPERSEDED,
        CONFLICT
    }
}
