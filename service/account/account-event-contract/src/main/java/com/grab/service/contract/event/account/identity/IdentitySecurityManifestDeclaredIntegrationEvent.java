package com.grab.service.contract.event.account.identity;

import com.grab.security.core.SecurityManifest;
import com.grab.security.core.SecurityManifestDeclaredIntegrationEvent;
import java.time.Instant;

public record IdentitySecurityManifestDeclaredIntegrationEvent(SecurityManifest manifest, String eventId,
                                                               String suppliedContentDigest, Instant publishedAt)
        implements SecurityManifestDeclaredIntegrationEvent {
    public IdentitySecurityManifestDeclaredIntegrationEvent(SecurityManifest manifest, String eventId) {
        this(manifest, eventId, manifest.contentDigest(), Instant.now());
    }
    @Override public String moduleKey() { return manifest.moduleKey(); }
    @Override public int securityRevision() { return manifest.securityRevision(); }
}

