package com.grab.security.adapter.aop;

import com.grab.security.core.scope.*;

import com.grab.security.adapter.security.SecurityContextActorResolver;
import com.grab.security.core.AuthenticatedActor;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

import java.util.Objects;
import java.util.Optional;

@Aspect
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class ScopeValidationAspect {

    private final ScopeAuthorizationEngine authorizationEngine;
    private final SpelScopeRequirementResolver requirementResolver;

    public ScopeValidationAspect(ScopeAuthorizationEngine authorizationEngine) {
        this(authorizationEngine, new SpelScopeRequirementResolver());
    }

    public ScopeValidationAspect(
            ScopeAuthorizationEngine authorizationEngine,
            SpelScopeRequirementResolver requirementResolver
    ) {
        this.authorizationEngine = Objects.requireNonNull(authorizationEngine, "authorizationEngine is required");
        this.requirementResolver = Objects.requireNonNull(requirementResolver, "requirementResolver is required");
    }

    @Before("@annotation(requireScope)")
    public void validateScope(JoinPoint joinPoint, RequireScope requireScope) {
        Optional<AuthenticatedActor> actor = SecurityContextActorResolver.currentAuthenticatedActor();
        ScopeRequirement requirement = requirementResolver.resolve(joinPoint, requireScope);
        authorizationEngine.authorize(actor, requirement);
    }
}
