package com.grab.service.authorizationserver.application.port.inbound;

public interface RegisterAccountUseCase {

    RegisterAccountResult register(RegisterAccountCommand command);

    record RegisterAccountCommand(
            String email,
            String username,
            String password,
            String firstName,
            String lastName
    ) {
    }

    record RegisterAccountResult(
            String iamUserId,
            String platformUserId,
            String email,
            String username
    ) {
    }
}
