package com.grab.service.authorizationserver.config;

import com.grab.service.authorizationserver.adapter.inbound.web.HttpSessionSelectedContextStore;
import com.grab.service.authorizationserver.adapter.outbound.jdbc.JdbcGrantFamilyStoreAdapter;
import com.grab.service.authorizationserver.core.grant.AuthorizationTokenSupport;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.endpoint.OidcParameterNames;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationCode;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.server.authorization.client.JdbcRegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;

import javax.sql.DataSource;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AuthorizationPersistenceTest extends PostgreSqlTestContainer {
    private static final OAuth2TokenType ID_TOKEN = new OAuth2TokenType(OidcParameterNames.ID_TOKEN);

    @Test
    void reloadsAuthorizationCodeAfterSavingAuthenticationVersion() {
        DataSource dataSource = createIsolatedDataSource("auth_persistence");
        Flyway flyway = Flyway.configure().dataSource(dataSource).locations("classpath:db/migration/authorization").load();
        flyway.migrate();

        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        AuthorizationIssuerSecurityConfig config = new AuthorizationIssuerSecurityConfig();
        RegisteredClientRepository clients = new JdbcRegisteredClientRepository(jdbc);
        HttpSessionSelectedContextStore contextStore = new HttpSessionSelectedContextStore();
        JdbcGrantFamilyStoreAdapter grantFamilies = new JdbcGrantFamilyStoreAdapter(jdbc, dataSource, testProperties());
        OAuth2AuthorizationService authorizations = config.authorizationService(jdbc, contextStore, grantFamilies);
        RegisteredClient client = RegisteredClient.withId("seller-client")
                .clientId("seller-bff")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("http://localhost:8080/login/oauth2/code/seller")
                .build();
        clients.save(client);

        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plusSeconds(60);
        OAuth2AuthorizationCode code = new OAuth2AuthorizationCode("test-code", issuedAt, expiresAt);
        OAuth2Authorization initial = OAuth2Authorization.withRegisteredClient(client)
                .principalName("seller")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .token(code)
                .build();
        authorizations.save(initial);

        OAuth2Authorization contextual = OAuth2Authorization.from(initial)
                .attribute(AuthorizationTokenSupport.VERSION, 3L)
                .build();
        authorizations.save(contextual);

        OAuth2TokenType codeType = new OAuth2TokenType("code");
        OAuth2Authorization restored = authorizations.findByToken("test-code", codeType);
        assertThat(restored).isNotNull();
        assertThat(restored.getAttributes()).containsEntry(AuthorizationTokenSupport.VERSION, 3L);
    }

    @Test
    void resolvesRotatedIdTokensAcrossMultipleRefreshesAndCascadesOnDelete() {
        DataSource dataSource = createIsolatedDataSource("auth_rotated_id_token");
        Flyway flyway = Flyway.configure().dataSource(dataSource).locations("classpath:db/migration/authorization").load();
        flyway.migrate();

        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        AuthorizationIssuerSecurityConfig config = new AuthorizationIssuerSecurityConfig();
        RegisteredClientRepository clients = new JdbcRegisteredClientRepository(jdbc);
        HttpSessionSelectedContextStore contextStore = new HttpSessionSelectedContextStore();
        JdbcGrantFamilyStoreAdapter grantFamilies = new JdbcGrantFamilyStoreAdapter(jdbc, dataSource, testProperties());
        OAuth2AuthorizationService authorizations = config.authorizationService(jdbc, contextStore, grantFamilies);

        RegisteredClient client = RegisteredClient.withId("seller-client")
                .clientId("seller-bff")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .authorizationGrantType(AuthorizationGrantType.REFRESH_TOKEN)
                .redirectUri("http://localhost:8080/login/oauth2/code/seller")
                .build();
        clients.save(client);

        Instant now = Instant.now();
        OidcIdToken idToken1 = new OidcIdToken("id-token-v1", now, now.plusSeconds(1800), Map.of("sub", "user-1", "sid", "sid-1"));
        OAuth2Authorization initial = OAuth2Authorization.withRegisteredClient(client)
                .id("auth-family-1")
                .principalName("user-1")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .token(idToken1, metadata -> metadata.put(OAuth2Authorization.Token.CLAIMS_METADATA_NAME, idToken1.getClaims()))
                .build();
        authorizations.save(initial);

        // First refresh replaces id-token-v1 with id-token-v2
        grantFamilies.recordRotatedIdToken(initial.getId(), idToken1.getTokenValue());
        OidcIdToken idToken2 = new OidcIdToken("id-token-v2", now.plusSeconds(60), now.plusSeconds(1860), Map.of("sub", "user-1", "sid", "sid-1"));
        OAuth2Authorization refreshed1 = OAuth2Authorization.from(initial)
                .token(idToken2, metadata -> metadata.put(OAuth2Authorization.Token.CLAIMS_METADATA_NAME, idToken2.getClaims()))
                .build();
        authorizations.save(refreshed1);

        // Second refresh replaces id-token-v2 with id-token-v3
        grantFamilies.recordRotatedIdToken(initial.getId(), idToken2.getTokenValue());
        OidcIdToken idToken3 = new OidcIdToken("id-token-v3", now.plusSeconds(120), now.plusSeconds(1920), Map.of("sub", "user-1", "sid", "sid-1"));
        OAuth2Authorization refreshed2 = OAuth2Authorization.from(refreshed1)
                .token(idToken3, metadata -> metadata.put(OAuth2Authorization.Token.CLAIMS_METADATA_NAME, idToken3.getClaims()))
                .build();
        authorizations.save(refreshed2);

        // All three ID tokens resolve to the same authorization
        assertThat(authorizations.findByToken("id-token-v1", ID_TOKEN))
                .isNotNull()
                .extracting(OAuth2Authorization::getId).isEqualTo("auth-family-1");
        assertThat(authorizations.findByToken("id-token-v2", ID_TOKEN))
                .isNotNull()
                .extracting(OAuth2Authorization::getId).isEqualTo("auth-family-1");
        assertThat(authorizations.findByToken("id-token-v3", ID_TOKEN))
                .isNotNull()
                .extracting(OAuth2Authorization::getId).isEqualTo("auth-family-1");

        // Unknown token still returns null
        assertThat(authorizations.findByToken("id-token-unknown", ID_TOKEN)).isNull();

        // Deleting parent authorization cascades to oauth2_rotated_id_token
        jdbc.update("DELETE FROM oauth2_authorization WHERE id = ?", "auth-family-1");
        Integer remaining = jdbc.queryForObject(
                "SELECT count(*) FROM oauth2_rotated_id_token WHERE authorization_id = ?",
                Integer.class, "auth-family-1");
        assertThat(remaining).isZero();
    }

    private static AuthorizationIssuerProperties testProperties() {
        return new AuthorizationIssuerProperties("http://localhost:9000",
                Duration.ofMinutes(15), Duration.ofDays(7), "http://localhost:8081", null, null, null, List.of(),
                1500, 3000, 30, 60, Duration.ofDays(1), 6021278L);
    }
}
