package com.grab.service.authorizationserver.core.logout;

import com.grab.service.authorizationserver.port.outbound.GrantFamilyStorePort;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.oidc.endpoint.OidcParameterNames;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RotatedIdTokenAuthorizationServiceTest {

    private static final OAuth2TokenType ID_TOKEN = new OAuth2TokenType(OidcParameterNames.ID_TOKEN);

    @Test
    void returnsDirectMatchWithoutQueryingRotatedIdTokens() {
        OAuth2AuthorizationService delegate = mock(OAuth2AuthorizationService.class);
        GrantFamilyStorePort grantFamilies = mock(GrantFamilyStorePort.class);
        RotatedIdTokenAuthorizationService service = new RotatedIdTokenAuthorizationService(delegate, grantFamilies);
        OAuth2Authorization authorization = sampleAuthorization("auth-1");

        when(delegate.findByToken("current-id-token", ID_TOKEN)).thenReturn(authorization);

        assertThat(service.findByToken("current-id-token", ID_TOKEN)).isSameAs(authorization);
        verifyNoInteractions(grantFamilies);
    }

    @Test
    void resolvesAuthorizationFromRotatedIdTokenWhenCurrentLookupMisses() {
        OAuth2AuthorizationService delegate = mock(OAuth2AuthorizationService.class);
        GrantFamilyStorePort grantFamilies = mock(GrantFamilyStorePort.class);
        RotatedIdTokenAuthorizationService service = new RotatedIdTokenAuthorizationService(delegate, grantFamilies);
        OAuth2Authorization authorization = sampleAuthorization("auth-1");

        when(delegate.findByToken("old-id-token", ID_TOKEN)).thenReturn(null);
        when(grantFamilies.findAuthorizationIdByRotatedIdToken("old-id-token")).thenReturn("auth-1");
        when(delegate.findById("auth-1")).thenReturn(authorization);

        assertThat(service.findByToken("old-id-token", ID_TOKEN)).isSameAs(authorization);
        verify(delegate).findById("auth-1");
    }

    @Test
    void doesNotFallbackForNonIdTokenLookups() {
        OAuth2AuthorizationService delegate = mock(OAuth2AuthorizationService.class);
        GrantFamilyStorePort grantFamilies = mock(GrantFamilyStorePort.class);
        RotatedIdTokenAuthorizationService service = new RotatedIdTokenAuthorizationService(delegate, grantFamilies);

        when(delegate.findByToken("tok", OAuth2TokenType.ACCESS_TOKEN)).thenReturn(null);
        when(delegate.findByToken("tok", OAuth2TokenType.REFRESH_TOKEN)).thenReturn(null);
        when(delegate.findByToken("tok", null)).thenReturn(null);

        assertThat(service.findByToken("tok", OAuth2TokenType.ACCESS_TOKEN)).isNull();
        assertThat(service.findByToken("tok", OAuth2TokenType.REFRESH_TOKEN)).isNull();
        assertThat(service.findByToken("tok", null)).isNull();
        verifyNoInteractions(grantFamilies);
    }

    @Test
    void returnsNullWhenUnknownIdTokenHintHasNoRotatedRecord() {
        OAuth2AuthorizationService delegate = mock(OAuth2AuthorizationService.class);
        GrantFamilyStorePort grantFamilies = mock(GrantFamilyStorePort.class);
        RotatedIdTokenAuthorizationService service = new RotatedIdTokenAuthorizationService(delegate, grantFamilies);

        when(delegate.findByToken("unknown-id-token", ID_TOKEN)).thenReturn(null);
        when(grantFamilies.findAuthorizationIdByRotatedIdToken("unknown-id-token")).thenReturn(null);

        assertThat(service.findByToken("unknown-id-token", ID_TOKEN)).isNull();
        verify(delegate, never()).findById(org.mockito.ArgumentMatchers.anyString());
    }

    private static OAuth2Authorization sampleAuthorization(String id) {
        RegisteredClient client = RegisteredClient.withId("reg-1")
                .clientId("seller-bff")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("http://localhost:8080/login/oauth2/code/seller")
                .build();
        return OAuth2Authorization.withRegisteredClient(client)
                .id(id)
                .principalName("user-1")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .build();
    }
}
