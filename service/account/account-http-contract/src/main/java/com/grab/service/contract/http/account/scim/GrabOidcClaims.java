package com.grab.service.contract.http.account.scim;

public final class GrabOidcClaims {
    public static final String SUB = "sub";
    public static final String PLATFORM_USER_ID = "platform_user_id";
    public static final String EMAIL = "email";
    public static final String ASSIGNMENT_ID = "assignment_id";
    public static final String SCOPE_KEY = "scope_key";
    public static final String SCOPE_ID = "scope_id";
    public static final String ROLE = "role";
    public static final String AUTHORITIES = "authorities";
    public static final String AUTHENTICATION_VERSION = "authentication_version";
    public static final String ONBOARDING_SCOPE = "seller:onboarding";

    private GrabOidcClaims() {}
}
