package com.grab.service.authorizationserver.application.port.outbound;

public interface PasswordVerifierPort {
    String encode(String rawPassword);

    boolean matches(String rawPassword, String encodedHash);
}
