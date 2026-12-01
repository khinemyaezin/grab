package com.grab.service.contract.http.account.scim;

import java.util.List;

public record ScimAccessContextExtension(
        List<ScimAccessContext> contexts
) {
    public static final String SCHEMA_URI = "urn:grab:params:scim:schemas:extension:AccessContexts";

    public ScimAccessContextExtension {
        contexts = contexts == null ? List.of() : List.copyOf(contexts);
    }
}
