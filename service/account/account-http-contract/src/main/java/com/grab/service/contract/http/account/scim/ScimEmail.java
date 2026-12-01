package com.grab.service.contract.http.account.scim;

public record ScimEmail(String value, String type, boolean primary) {
    public ScimEmail(String value) {
        this(value, "work", true);
    }
}
