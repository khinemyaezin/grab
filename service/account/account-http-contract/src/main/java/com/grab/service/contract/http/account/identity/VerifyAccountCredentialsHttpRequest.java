package com.grab.service.contract.http.account.identity;

public record VerifyAccountCredentialsHttpRequest(String email, String password) {
    @Override
    public String toString() {
        return "VerifyAccountCredentialsHttpRequest[redacted]";
    }
}
