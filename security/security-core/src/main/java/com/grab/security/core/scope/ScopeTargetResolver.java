package com.grab.security.core.scope;

public interface ScopeTargetResolver {

    String resourceType();

    ScopeTargetResolution resolve(String resourceId);
}
