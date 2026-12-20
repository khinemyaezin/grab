package com.grab.service.contract.http.account.identity;

public record RegisterSellerUserHttpRequest(String email, String password) {
    @Override
    public String toString() {
        return "RegisterSellerUserHttpRequest[redacted]";
    }
}
