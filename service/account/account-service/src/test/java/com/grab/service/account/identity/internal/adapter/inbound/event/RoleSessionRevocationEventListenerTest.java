package com.grab.service.account.identity.internal.adapter.inbound.event;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.id.impl.CommonId;
import com.identity.application.model.write.RevokeSessionsByRoleCommand;
import com.identity.domain.event.RoleAuthorityChangedEvent;
import com.identity.domain.event.RoleStatusChangedEvent;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class RoleSessionRevocationEventListenerTest {

    @Test
    void onRoleAuthorityChanged_dispatchesScopedRevocationForCustomRole() {
        CommandBus commandBus = mock(CommandBus.class);
        RoleSessionRevocationEventListener listener = new RoleSessionRevocationEventListener(commandBus);
        RoleAuthorityChangedEvent event = new RoleAuthorityChangedEvent(
                new CommonId("role-1"),
                "CATALOG_MANAGER",
                "merchant.account",
                "mer-1",
                "CATALOG_EDIT",
                false,
                LocalDateTime.now()
        );

        listener.onRoleAuthorityChanged(event);

        ArgumentCaptor<RevokeSessionsByRoleCommand> captor = ArgumentCaptor.forClass(RevokeSessionsByRoleCommand.class);
        verify(commandBus).dispatch(captor.capture());
        RevokeSessionsByRoleCommand dispatched = captor.getValue();
        assertThat(dispatched.scopeKey()).isEqualTo("merchant.account");
        assertThat(dispatched.scopeId()).isEqualTo("mer-1");
        assertThat(dispatched.roleCode()).isEqualTo("CATALOG_MANAGER");
    }

    @Test
    void onRoleAuthorityChanged_ignoresGlobalSystemRole() {
        CommandBus commandBus = mock(CommandBus.class);
        RoleSessionRevocationEventListener listener = new RoleSessionRevocationEventListener(commandBus);
        RoleAuthorityChangedEvent event = new RoleAuthorityChangedEvent(
                new CommonId("role-sys"),
                "MERCHANT_ADMIN",
                null,
                null,
                "CATALOG_EDIT",
                true,
                LocalDateTime.now()
        );

        listener.onRoleAuthorityChanged(event);

        verifyNoInteractions(commandBus);
    }

    @Test
    void onRoleStatusChanged_revokesWhenDeactivatedAndIgnoresActivation() {
        CommandBus commandBus = mock(CommandBus.class);
        RoleSessionRevocationEventListener listener = new RoleSessionRevocationEventListener(commandBus);
        RoleStatusChangedEvent activated = new RoleStatusChangedEvent(
                new CommonId("role-1"),
                "ORDER_CLERK",
                "merchant.account",
                "mer-1",
                true,
                LocalDateTime.now()
        );
        listener.onRoleStatusChanged(activated);
        verifyNoInteractions(commandBus);

        RoleStatusChangedEvent deactivated = new RoleStatusChangedEvent(
                new CommonId("role-1"),
                "ORDER_CLERK",
                "merchant.account",
                "mer-1",
                false,
                LocalDateTime.now()
        );
        listener.onRoleStatusChanged(deactivated);
        verify(commandBus).dispatch(new RevokeSessionsByRoleCommand("merchant.account", "mer-1", "ORDER_CLERK"));
    }
}
