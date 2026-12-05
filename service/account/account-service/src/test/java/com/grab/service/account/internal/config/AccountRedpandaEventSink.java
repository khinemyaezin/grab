package com.grab.service.account.internal.config;

import com.grab.framework.logger.slf4j.TraceContext;
import com.grab.framework.outbox.OutboxDeliveryContext;
import com.grab.framework.security.SecurityManifestDeclaredIntegrationEvent;
import com.grab.framework.security.role.RoleDeclarationDeclaredIntegrationEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
class AccountRedpandaEventSink {

    private final AccountRedpandaEventObserver observer;

    AccountRedpandaEventSink(AccountRedpandaEventObserver observer) {
        this.observer = observer;
    }

    @EventListener
    void onSecurityManifestDeclared(SecurityManifestDeclaredIntegrationEvent event) {
        UUID eventId = OutboxDeliveryContext.currentEventId().orElse(null);
        String traceId = TraceContext.current();
        observer.onManifestReceived(event, eventId, traceId);
    }

    @EventListener
    void onRoleDeclarationDeclared(RoleDeclarationDeclaredIntegrationEvent event) {
        UUID eventId = OutboxDeliveryContext.currentEventId().orElse(null);
        observer.onRoleDeclarationReceived(event, eventId);
    }
}
