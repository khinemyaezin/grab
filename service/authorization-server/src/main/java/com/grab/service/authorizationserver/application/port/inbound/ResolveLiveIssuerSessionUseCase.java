package com.grab.service.authorizationserver.application.port.inbound;

public interface ResolveLiveIssuerSessionUseCase {

    boolean isSessionLive(String iamUserId, long loginVersion);
}
