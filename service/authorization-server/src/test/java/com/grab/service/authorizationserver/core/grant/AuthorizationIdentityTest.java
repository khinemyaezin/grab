package com.grab.service.authorizationserver.core.grant;

import com.grab.service.authorizationserver.core.user.ContextSelectionService;
import com.grab.service.authorizationserver.core.user.IamUser;
import com.grab.service.authorizationserver.core.user.IamUserRepository;
import com.grab.service.authorizationserver.core.user.SelectedContext;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

import static com.grab.service.authorizationserver.core.grant.AuthorizationTokenSupport.VERSION;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthorizationIdentityTest {

    private IamUserRepository users;
    private ContextSelectionService contextSelectionService;
    private AuthorizationIdentity identityService;

    @BeforeEach
    void setUp() {
        users = mock(IamUserRepository.class);
        contextSelectionService = mock(ContextSelectionService.class);
        identityService = new AuthorizationIdentity(users, new SimpleMeterRegistry(), contextSelectionService);
    }

    @Test
    void liveReturnsIdentityWhenUserAndSelectedContextAreLive() {
        IamUser user = new IamUser(
                "iam-1", "seller", "seller@grab.test", "hash", "Sam", "Lee",
                true, "plat-1", 2L, Set.of(), Instant.now(), Instant.now()
        );
        when(users.findById("iam-1")).thenReturn(Optional.of(user));
        SelectedContext selected = new SelectedContext(
                "assign-1", "plat-1", "merchant.account", "mer-1", "STAFF", "Store", Set.of(), false
        );
        when(contextSelectionService.isSelectedContextLive("iam-1", selected)).thenReturn(true);

        OAuth2Authorization authorization = authorization("iam-1", 2L, selected);
        AuthorizationIdentity.Identity liveIdentity = identityService.live(authorization);

        assertThat(liveIdentity).isNotNull();
        assertThat(liveIdentity.subject().userId()).isEqualTo("iam-1");
    }

    @Test
    void liveReturnsNullWhenSelectedContextWasRevoked() {
        IamUser user = new IamUser(
                "iam-1", "seller", "seller@grab.test", "hash", "Sam", "Lee",
                true, "plat-1", 2L, Set.of(), Instant.now(), Instant.now()
        );
        when(users.findById("iam-1")).thenReturn(Optional.of(user));
        SelectedContext selected = new SelectedContext(
                "assign-1", "plat-1", "merchant.account", "mer-1", null, null, Set.of(), false
        );
        when(contextSelectionService.isSelectedContextLive("iam-1", selected)).thenReturn(false);

        OAuth2Authorization authorization = authorization("iam-1", 2L, selected);
        AuthorizationIdentity.Identity liveIdentity = identityService.live(authorization);

        assertThat(liveIdentity).isNull();
    }

    private static OAuth2Authorization authorization(
            String principalName,
            long version,
            SelectedContext selected
    ) {
        RegisteredClient client = RegisteredClient.withId("client-1")
                .clientId("seller-bff")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("http://localhost:8080/callback")
                .build();
        OAuth2Authorization base = OAuth2Authorization.withRegisteredClient(client)
                .id("auth-1")
                .principalName(principalName)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .attribute(VERSION, version)
                .build();
        return selected.storeIn(base);
    }
}
