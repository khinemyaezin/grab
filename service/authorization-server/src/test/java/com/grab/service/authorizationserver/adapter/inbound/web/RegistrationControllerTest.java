package com.grab.service.authorizationserver.adapter.inbound.web;

import com.grab.service.authorizationserver.application.port.inbound.RegisterAccountUseCase;
import com.grab.service.authorizationserver.application.port.inbound.RegisterAccountUseCase.RegisterAccountCommand;
import com.grab.service.authorizationserver.application.port.inbound.RegisterAccountUseCase.RegisterAccountResult;
import com.grab.service.authorizationserver.domain.exception.AuthorizationDomainError;
import com.grab.service.authorizationserver.domain.exception.AuthorizationDomainException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ui.ConcurrentModel;
import org.springframework.ui.Model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RegistrationControllerTest {
    private RegisterAccountUseCase registerAccountUseCase;
    private RegistrationController controller;

    @BeforeEach
    void setUp() {
        registerAccountUseCase = mock(RegisterAccountUseCase.class);
        controller = new RegistrationController(registerAccountUseCase);
    }

    @Test
    void showsRegisterForm() {
        assertThat(controller.showRegisterForm()).isEqualTo("register");
    }

    @Test
    void delegatesRegistrationAndRedirectsOnSuccess() {
        RegisterAccountCommand expected = new RegisterAccountCommand(
                "jane@example.com", "user1", "ValidPass123!", "Jane", "Doe"
        );
        when(registerAccountUseCase.register(expected))
                .thenReturn(new RegisterAccountResult("iam-1", "plat-1", "jane@example.com", "user1"));

        Model model = new ConcurrentModel();
        String view = controller.handleRegister("jane@example.com", "user1", "ValidPass123!", "Jane", "Doe", model);

        assertThat(view).isEqualTo("redirect:/login?registered");
        verify(registerAccountUseCase).register(expected);
    }

    @Test
    void preservesNonPasswordFieldsWhenDomainValidationFails() {
        when(registerAccountUseCase.register(any(RegisterAccountCommand.class)))
                .thenThrow(new AuthorizationDomainException(
                        new AuthorizationDomainError.InvalidEmail("invalid-email"),
                        "Please provide a valid email address."
                ));

        Model model = new ConcurrentModel();
        String view = controller.handleRegister(" Invalid-Email ", " user1 ", "ValidPass123!", " Jane ", " Doe ", model);

        assertThat(view).isEqualTo("register");
        assertThat(model.getAttribute("error")).isEqualTo("Please provide a valid email address.");
        assertThat(model.getAttribute("email")).isEqualTo("invalid-email");
        assertThat(model.getAttribute("username")).isEqualTo("user1");
        assertThat(model.getAttribute("firstName")).isEqualTo("Jane");
        assertThat(model.getAttribute("lastName")).isEqualTo("Doe");
    }

    @Test
    void preservesFieldsWhenProvisioningIsUnavailable() {
        when(registerAccountUseCase.register(any(RegisterAccountCommand.class)))
                .thenThrow(new AuthorizationDomainException(
                        new AuthorizationDomainError.ProvisioningUnavailable(),
                        "Unable to complete account setup right now. Please try again."
                ));

        Model model = new ConcurrentModel();
        String view = controller.handleRegister("jane@example.com", "user1", "ValidPass123!", "Jane", "Doe", model);

        assertThat(view).isEqualTo("register");
        assertThat(model.getAttribute("error")).isEqualTo("Unable to complete account setup right now. Please try again.");
        assertThat(model.getAttribute("email")).isEqualTo("jane@example.com");
        assertThat(model.getAttribute("username")).isEqualTo("user1");
        assertThat(model.getAttribute("firstName")).isEqualTo("Jane");
        assertThat(model.getAttribute("lastName")).isEqualTo("Doe");
    }
}
