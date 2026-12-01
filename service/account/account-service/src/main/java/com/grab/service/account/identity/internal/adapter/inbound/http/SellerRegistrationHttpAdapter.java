package com.grab.service.account.identity.internal.adapter.inbound.http;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.RegisterSellerUserHttpMapper;
import com.grab.service.contract.http.account.identity.RegisterSellerUserHttpRequest;
import com.grab.service.contract.http.account.identity.SellerRegistrationHttpResponse;
import com.identity.application.exception.IdentityServiceException;
import com.identity.application.model.write.RegisterCommand;
import com.identity.application.model.write.UserProfileResult;
import com.identity.domain.exception.IdentityDomainValidationException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.sql.SQLException;

@RestController
@RequestMapping("/internal/v1/identity/registrations")
public class SellerRegistrationHttpAdapter {

    private final CommandBus commandBus;
    private final RegisterSellerUserHttpMapper mapper;

    public SellerRegistrationHttpAdapter(
            @Qualifier("accountCommandBus") CommandBus commandBus,
            RegisterSellerUserHttpMapper mapper) {
        this.commandBus = commandBus;
        this.mapper = mapper;
    }

    @PostMapping
    public ResponseEntity<SellerRegistrationHttpResponse> registerUser(@RequestBody RegisterSellerUserHttpRequest request) {
        if (request.password() == null || request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            return ResponseEntity.ok(new SellerRegistrationHttpResponse("INVALID_INPUT", null, null, null, null));
        }
        try {
            RegisterCommand command = mapper.toCommand(request);
            UserProfileResult result = commandBus.dispatch(command);
            return ResponseEntity.ok(new SellerRegistrationHttpResponse(
                    "CREATED", result.id(), result.email(), result.status(), result.createdAt()));
        } catch (IdentityServiceException exception) {
            if ("idt.service.user.email_already_exists".equals(exception.getMessageSource().code())) {
                return ResponseEntity.ok(new SellerRegistrationHttpResponse("EMAIL_EXISTS", null, null, null, null));
            }
            throw exception;
        } catch (IdentityDomainValidationException exception) {
            return ResponseEntity.ok(new SellerRegistrationHttpResponse("INVALID_INPUT", null, null, null, null));
        } catch (RuntimeException exception) {
            if (isUniqueConstraintViolation(exception)) {
                return ResponseEntity.ok(new SellerRegistrationHttpResponse("EMAIL_EXISTS", null, null, null, null));
            }
            throw exception;
        }
    }

    private boolean isUniqueConstraintViolation(Throwable failure) {
        Throwable cause = failure;
        while (cause != null && cause.getCause() != cause) {
            if (cause instanceof SQLException sqlException && "23505".equals(sqlException.getSQLState())) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }
}
