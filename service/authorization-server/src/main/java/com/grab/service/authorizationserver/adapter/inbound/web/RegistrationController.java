package com.grab.service.authorizationserver.adapter.inbound.web;

import com.grab.service.authorizationserver.application.port.inbound.RegisterAccountUseCase;
import com.grab.service.authorizationserver.application.port.inbound.RegisterAccountUseCase.RegisterAccountCommand;
import com.grab.service.authorizationserver.domain.exception.AuthorizationDomainException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Locale;

@Controller
public class RegistrationController {

    private final RegisterAccountUseCase registerAccountUseCase;

    public RegistrationController(RegisterAccountUseCase registerAccountUseCase) {
        this.registerAccountUseCase = registerAccountUseCase;
    }

    @GetMapping("/register")
    public String showRegisterForm() {
        return "register";
    }

    @PostMapping("/register")
    public String handleRegister(
            @RequestParam("email") String email,
            @RequestParam(value = "username", required = false) String username,
            @RequestParam("password") String password,
            @RequestParam(value = "firstName", required = false) String firstName,
            @RequestParam(value = "lastName", required = false) String lastName,
            Model model
    ) {
        RegisterAccountCommand command = new RegisterAccountCommand(email, username, password, firstName, lastName);
        try {
            registerAccountUseCase.register(command);
            return "redirect:/login?registered";
        } catch (AuthorizationDomainException exception) {
            preserveFormFields(model, email, username, firstName, lastName);
            model.addAttribute("error", exception.getMessage());
            return "register";
        }
    }

    private static void preserveFormFields(
            Model model,
            String email,
            String username,
            String firstName,
            String lastName
    ) {
        String normalizedEmail = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        model.addAttribute("email", normalizedEmail);
        model.addAttribute("username", username != null ? username.trim() : "");
        model.addAttribute("firstName", firstName != null ? firstName.trim() : "");
        model.addAttribute("lastName", lastName != null ? lastName.trim() : "");
    }
}
