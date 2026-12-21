package com.grab.service.account.identity.internal.adapter.inbound.http;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.RegisterSellerUserHttpMapper;
import com.grab.service.contract.http.account.identity.RegisterSellerUserHttpRequest;
import com.grab.service.contract.http.account.identity.SellerRegistrationHttpResponse;
import com.identity.application.model.write.RegisterCommand;
import com.identity.application.model.write.UserProfileResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1/identity/registrations")
public class SellerRegistrationHttpAdapter {

    private final CommandBus commandBus;
    private final RegisterSellerUserHttpMapper mapper;

    public SellerRegistrationHttpAdapter(
            @Qualifier("accountCommandBus") CommandBus commandBus,
            RegisterSellerUserHttpMapper mapper
    ) {
        this.commandBus = commandBus;
        this.mapper = mapper;
    }

    @PostMapping
    public ResponseEntity<SellerRegistrationHttpResponse> registerUser(
            @RequestBody RegisterSellerUserHttpRequest request
    ) {
        RegisterCommand command = mapper.toCommand(request);
        UserProfileResult result = commandBus.dispatch(command);
        SellerRegistrationHttpResponse response = mapper.toResponse(result);
        return ResponseEntity.ok(response);
    }
}
