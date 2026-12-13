package com.grab.service.account.internal.config;

import com.grab.security.core.SecurityManifestDeclaredIntegrationEvent;
import com.grab.security.core.role.RoleDeclarationDeclaredIntegrationEvent;

import java.util.UUID;

interface AccountRedpandaEventObserver {

    void onManifestReceived(SecurityManifestDeclaredIntegrationEvent event, UUID eventId, String traceId);

    void onRoleDeclarationReceived(RoleDeclarationDeclaredIntegrationEvent event, UUID eventId);
}
