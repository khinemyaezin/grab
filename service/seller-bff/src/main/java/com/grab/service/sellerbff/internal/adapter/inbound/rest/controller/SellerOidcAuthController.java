package com.grab.service.sellerbff.internal.adapter.inbound.rest.controller;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.SellerAuthUrlResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.SellerCsrfResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.SellerLogoutResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerOidcAuthCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerOidcAuthQueryService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Objects;

@RestController
@RequestMapping("/api/v1/identity/auth")
public class SellerOidcAuthController {

    private final SellerOidcAuthQueryService oidcAuthQueryService;
    private final SellerOidcAuthCommandService oidcAuthCommandService;

    public SellerOidcAuthController(
            SellerOidcAuthQueryService oidcAuthQueryService,
            SellerOidcAuthCommandService oidcAuthCommandService
    ) {
        this.oidcAuthQueryService = Objects.requireNonNull(oidcAuthQueryService, "oidcAuthQueryService is required");
        this.oidcAuthCommandService = Objects.requireNonNull(
                oidcAuthCommandService,
                "oidcAuthCommandService is required"
        );
    }

    @GetMapping("/csrf")
    public ResponseEntity<EntityModel<SellerCsrfResponse>> csrf(CsrfToken token) {
        SellerCsrfResponse value = new SellerCsrfResponse(token.getHeaderName(), token.getParameterName(), token.getToken());
        EntityModel<SellerCsrfResponse> model = EntityModel.of(value);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(model);
    }

    @GetMapping("/register-url")
    public ResponseEntity<EntityModel<SellerAuthUrlResponse>> registerUrl() {
        URI registerUri = oidcAuthQueryService.getRegisterUri();
        SellerAuthUrlResponse dto = new SellerAuthUrlResponse(registerUri.toString());
        EntityModel<SellerAuthUrlResponse> model = EntityModel.of(dto);
        return ResponseEntity.ok(model);
    }

    @PostMapping("/register")
    public ResponseEntity<Void> register() {
        URI registerUri = oidcAuthQueryService.getRegisterUri();
        return ResponseEntity.status(HttpStatus.SEE_OTHER).location(registerUri).build();
    }

    @GetMapping("/logout-url")
    public ResponseEntity<EntityModel<SellerAuthUrlResponse>> logoutUrl(Authentication authentication) {
        URI destination = oidcAuthQueryService.resolveLogoutUri(authentication);
        SellerAuthUrlResponse dto = new SellerAuthUrlResponse(destination.toString());
        EntityModel<SellerAuthUrlResponse> model = EntityModel.of(dto);
        return ResponseEntity.ok(model);
    }

    @PostMapping("/logout")
    public ResponseEntity<EntityModel<SellerLogoutResponse>> logout(
            Authentication authentication,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        SellerLogoutResponse logoutResponse = oidcAuthCommandService.logout(authentication, request, response);
        EntityModel<SellerLogoutResponse> model = EntityModel.of(logoutResponse);
        return ResponseEntity.ok()
                .header("Referrer-Policy", "no-referrer")
                .cacheControl(CacheControl.noStore())
                .body(model);
    }
}
