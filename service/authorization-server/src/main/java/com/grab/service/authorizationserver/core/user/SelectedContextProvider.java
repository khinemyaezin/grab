package com.grab.service.authorizationserver.core.user;

import java.util.Optional;

public interface SelectedContextProvider {
    Optional<SelectedContext> current();
}
