package com.grab.service.sellerbff.internal.adapter.inbound.rest.controller;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.SellerCsrfResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerOidcAuthCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerOidcAuthQueryService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Map;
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
    public ResponseEntity<EntityModel<Map<String, String>>> registerUrl() {
        URI registerUri = oidcAuthQueryService.getRegisterUri();
        EntityModel<Map<String, String>> model = EntityModel.of(Map.of("url", registerUri.toString()));
        return ResponseEntity.ok(model);
    }

    @PostMapping("/register")
    public ResponseEntity<Void> register() {
        URI registerUri = oidcAuthQueryService.getRegisterUri();
        return ResponseEntity.status(HttpStatus.SEE_OTHER).location(registerUri).build();
    }

    @GetMapping("/logout-url")
    public ResponseEntity<EntityModel<Map<String, String>>> logoutUrl() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        URI destination = oidcAuthQueryService.resolveLogoutUri(auth);
        EntityModel<Map<String, String>> model = EntityModel.of(Map.of("url", destination.toString()));
        return ResponseEntity.ok(model);
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(HttpServletRequest request, HttpServletResponse response) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        URI destination = oidcAuthQueryService.resolveLogoutUri(auth);
        oidcAuthCommandService.logout(auth, request, response);
        return ResponseEntity.ok()
                .header("Referrer-Policy", "no-referrer")
                .cacheControl(CacheControl.noStore())
                .body(Map.of("logoutUrl", destination.toString()));
    }
}
