package com.grab.security.core;

import java.io.Serializable;

public record AccessContext(
        String assignmentId,
        String scopeKey,
        String scopeId
) implements Serializable {
}
