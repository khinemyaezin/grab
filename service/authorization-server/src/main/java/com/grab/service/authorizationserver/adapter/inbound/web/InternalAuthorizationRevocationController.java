package com.grab.service.authorizationserver.adapter.inbound.web;

import com.grab.service.authorizationserver.config.AuthorizationClientPolicies;
import com.grab.service.authorizationserver.core.grant.AuthorizationTokenSupport;
import com.grab.service.authorizationserver.core.user.IamAccessContextRepository;
import com.grab.service.authorizationserver.core.user.IamUser;
import com.grab.service.authorizationserver.core.user.IamUserRepository;
import com.grab.service.authorizationserver.core.user.SelectedContext;
import com.grab.service.authorizationserver.port.outbound.GrantFamilyStorePort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@RestController
@RequestMapping("/internal/v1/oauth2/revocations")
public class InternalAuthorizationRevocationController {

    private final RegisteredClientRepository registeredClients;
    private final AuthorizationClientPolicies clientPolicies;
    private final PasswordEncoder passwordEncoder;
    private final IamUserRepository users;
    private final IamAccessContextRepository accessContexts;
    private final GrantFamilyStorePort grantFamilies;
    private final OAuth2AuthorizationService authorizations;

    public InternalAuthorizationRevocationController(
            RegisteredClientRepository registeredClients,
            AuthorizationClientPolicies clientPolicies,
            PasswordEncoder passwordEncoder,
            IamUserRepository users,
            IamAccessContextRepository accessContexts,
            GrantFamilyStorePort grantFamilies,
            OAuth2AuthorizationService authorizations) {
        this.registeredClients = registeredClients;
        this.clientPolicies = clientPolicies;
        this.passwordEncoder = passwordEncoder;
        this.users = users;
        this.accessContexts = accessContexts;
        this.grantFamilies = grantFamilies;
        this.authorizations = authorizations;
    }

    @PostMapping("/scope-user")
    public ResponseEntity<Void> revokeScopeUserAuthorizations(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorizationHeader,
            @RequestBody RevokeScopeUserRequest request) {
        if (!isAuthorizedClient(authorizationHeader)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if (request == null || isBlank(request.platformUserId())
                || isBlank(request.scopeKey()) || isBlank(request.scopeId())) {
            return ResponseEntity.badRequest().build();
        }

        Optional<IamUser> iamUserOptional = users.findByPlatformUserId(request.platformUserId());
        if (iamUserOptional.isEmpty()) {
            iamUserOptional = users.findById(request.platformUserId());
        }
        if (iamUserOptional.isEmpty()) {
            return ResponseEntity.noContent().build();
        }

        IamUser iamUser = iamUserOptional.get();
        String iamUserId = iamUser.id();
        accessContexts.deleteByUserIdAndScope(iamUserId, request.scopeKey(), request.scopeId());

        List<String> authorizationIds = grantFamilies.findAuthorizationIdsByPrincipalName(iamUserId);
        for (String authorizationId : authorizationIds) {
            grantFamilies.inTransaction(() -> {
                if (!grantFamilies.lock(authorizationId)) {
                    return null;
                }
                OAuth2Authorization found = authorizations.findById(authorizationId);
                if (found == null) {
                    return null;
                }
                SelectedContext context = SelectedContext.from(found);
                if (context != null
                        && Objects.equals(request.scopeKey(), context.scopeKey())
                        && Objects.equals(request.scopeId(), context.scopeId())) {
                    AuthorizationTokenSupport.invalidate(authorizations, found);
                }
                return null;
            });
        }

        return ResponseEntity.noContent().build();
    }

    private boolean isAuthorizedClient(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Basic ")) {
            return false;
        }
        String encoded = authorizationHeader.substring(6).trim();
        byte[] decodedBytes;
        try {
            decodedBytes = Base64.getDecoder().decode(encoded);
        } catch (IllegalArgumentException ignored) {
            return false;
        }
        String decoded = new String(decodedBytes, StandardCharsets.UTF_8);
        int separator = decoded.indexOf(':');
        if (separator <= 0) {
            return false;
        }
        String clientId = decoded.substring(0, separator);
        String clientSecret = decoded.substring(separator + 1);
        if (!clientPolicies.isActive(clientId)) {
            return false;
        }
        RegisteredClient client = registeredClients.findByClientId(clientId);
        if (client == null || client.getClientSecret() == null) {
            return false;
        }
        return passwordEncoder.matches(clientSecret, client.getClientSecret());
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public record RevokeScopeUserRequest(
            String platformUserId,
            String scopeKey,
            String scopeId
    ) {
    }
}
