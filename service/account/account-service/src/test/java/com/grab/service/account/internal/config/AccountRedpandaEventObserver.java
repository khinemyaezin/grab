package com.grab.service.account.internal.config;

import com.grab.framework.security.SecurityManifestDeclaredIntegrationEvent;
import com.grab.framework.security.role.RoleDeclarationDeclaredIntegrationEvent;

import java.util.UUID;

interface AccountRedpandaEventObserver {

    void onManifestReceived(SecurityManifestDeclaredIntegrationEvent event, UUID eventId, String traceId);

    void onRoleDeclarationReceived(RoleDeclarationDeclaredIntegrationEvent event, UUID eventId);
}
