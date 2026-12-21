package com.grab.service.authorizationserver.config;

import com.grab.service.authorizationserver.application.port.inbound.AuthenticateAccountUseCase;
import com.grab.service.authorizationserver.application.port.inbound.RegisterAccountUseCase;
import com.grab.service.authorizationserver.application.port.inbound.ResolveLiveIssuerSessionUseCase;
import com.grab.service.authorizationserver.application.port.inbound.RevokeScopeAuthorizationsUseCase;
import com.grab.service.authorizationserver.application.port.outbound.PasswordVerifierPort;
import com.grab.service.authorizationserver.application.port.outbound.ScopeSessionRevokerPort;
import com.grab.service.authorizationserver.application.service.AuthenticateAccountService;
import com.grab.service.authorizationserver.application.service.RegisterAccountService;
import com.grab.service.authorizationserver.application.service.ResolveLiveIssuerSessionService;
import com.grab.service.authorizationserver.application.service.RevokeScopeAuthorizationsService;
import com.grab.service.authorizationserver.core.user.IamAccessContextRepository;
import com.grab.service.authorizationserver.core.user.IamUserRepository;
import com.grab.service.authorizationserver.port.outbound.ScimClientPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class AuthorizationApplicationConfig {

    @Bean
    public RegisterAccountUseCase registerAccountUseCase(
            IamUserRepository users,
            PasswordVerifierPort passwordVerifier,
            ScimClientPort scimClient
    ) {
        return new RegisterAccountService(users, passwordVerifier, scimClient);
    }

    @Bean
    public AuthenticateAccountUseCase authenticateAccountUseCase(
            IamUserRepository users,
            PasswordVerifierPort passwordVerifier
    ) {
        return new AuthenticateAccountService(users, passwordVerifier);
    }

    @Bean
    public ResolveLiveIssuerSessionUseCase resolveLiveIssuerSessionUseCase(IamUserRepository users) {
        return new ResolveLiveIssuerSessionService(users);
    }

    @Bean
    public RevokeScopeAuthorizationsUseCase revokeScopeAuthorizationsUseCase(
            IamUserRepository users,
            IamAccessContextRepository accessContexts,
            ScopeSessionRevokerPort sessionRevoker
    ) {
        return new RevokeScopeAuthorizationsService(users, accessContexts, sessionRevoker);
    }
}
