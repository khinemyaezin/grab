package com.grab.service.authorizationserver.core.user;

import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;

import java.util.Optional;

public class ContextAwareOAuth2AuthorizationService implements OAuth2AuthorizationService {
    private final OAuth2AuthorizationService delegate;
    private final SelectedContextProvider selectedContextProvider;

    public ContextAwareOAuth2AuthorizationService(OAuth2AuthorizationService delegate,
                                                  SelectedContextProvider selectedContextProvider) {
        this.delegate = delegate;
        this.selectedContextProvider = selectedContextProvider;
    }

    @Override
    public void save(OAuth2Authorization authorization) {
        OAuth2Authorization toSave = authorization;
        if (toSave != null && AuthorizationGrantType.AUTHORIZATION_CODE.equals(toSave.getAuthorizationGrantType())) {
            Optional<SelectedContext> selectedOptional = selectedContextProvider.current();
            if (selectedOptional.isPresent()) {
                SelectedContext selected = selectedOptional.get();
                toSave = selected.storeIn(toSave);
            }
        }
        delegate.save(toSave);
    }

    @Override
    public void remove(OAuth2Authorization authorization) {
        delegate.remove(authorization);
    }

    @Override
    public OAuth2Authorization findById(String id) {
        return delegate.findById(id);
    }

    @Override
    public OAuth2Authorization findByToken(String token, OAuth2TokenType tokenType) {
        return delegate.findByToken(token, tokenType);
    }
}
