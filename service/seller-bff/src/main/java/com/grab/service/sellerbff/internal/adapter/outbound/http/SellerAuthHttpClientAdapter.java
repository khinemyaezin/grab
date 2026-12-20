package com.grab.service.sellerbff.internal.adapter.outbound.http;

import com.grab.framework.exception.DownstreamServiceException;
import com.grab.framework.exception.ErrorCategory;
import com.grab.framework.exception.RemoteDomainException;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.contract.http.account.identity.RegisterSellerUserHttpRequest;
import com.grab.service.contract.http.account.identity.SellerRegistrationHttpResponse;
import com.grab.service.sellerbff.internal.adapter.outbound.http.mapper.SellerAuthHttpClientMapper;
import com.grab.service.sellerbff.port.outbound.SellerAuthOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerAuthOutboundPort.SellerAuthRegistrationException.Reason;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
public class SellerAuthHttpClientAdapter implements SellerAuthOutboundPort {

    private static final Logger log = Loggers.getLogger(SellerAuthHttpClientAdapter.class);
    private static final String SERVICE_NAME = "account-service";
    private static final String EMAIL_EXISTS_CODE = "idt.service.user.email_already_exists";

    private final WebClient accountWebClient;
    private final WebClientExecutor executor;
    private final SellerAuthHttpClientMapper mapper;

    public SellerAuthHttpClientAdapter(
            @Qualifier("accountWebClient") WebClient accountWebClient,
            WebClientExecutor executor,
            SellerAuthHttpClientMapper mapper) {
        this.accountWebClient = accountWebClient;
        this.executor = executor;
        this.mapper = mapper;
    }

    @Override
    public SellerUserRegistrationResult registerUser(String email, String password) {
        RegisterSellerUserHttpRequest request = mapper.toRequest(email, password);
        try {
            SellerRegistrationHttpResponse result = executor.call(SERVICE_NAME, () ->
                    accountWebClient.post()
                            .uri("/internal/v1/identity/registrations")
                            .bodyValue(request)
                            .retrieve()
                            .bodyToMono(SellerRegistrationHttpResponse.class));
            if (result == null) {
                throw new SellerAuthRegistrationException(
                        Reason.UNAVAILABLE,
                        "Authentication is temporarily unavailable"
                );
            }
            if ("EMAIL_EXISTS".equalsIgnoreCase(result.status())) {
                throw new SellerAuthRegistrationException(
                        Reason.EMAIL_EXISTS,
                        "A user with this email already exists"
                );
            }
            if ("INVALID_INPUT".equalsIgnoreCase(result.status())) {
                throw new SellerAuthRegistrationException(
                        Reason.INVALID_INPUT,
                        "Registration details are invalid"
                );
            }
            return mapper.toResult(result);
        } catch (RemoteDomainException exception) {
            throw translateRemoteDomainError(exception);
        } catch (DownstreamServiceException exception) {
            log.warn("Account registration HTTP call failed: {}", exception.getMessage());
            throw new SellerAuthRegistrationException(
                    Reason.UNAVAILABLE,
                    "Authentication is temporarily unavailable"
            );
        }
    }

    private SellerAuthRegistrationException translateRemoteDomainError(RemoteDomainException exception) {
        String code = exception.getMessageSource() == null ? null : exception.getMessageSource().code();
        ErrorCategory category = exception.getMessageSource() == null ? null : exception.getMessageSource().kind();
        if (EMAIL_EXISTS_CODE.equals(code) || category == ErrorCategory.CONFLICT) {
            return new SellerAuthRegistrationException(
                    Reason.EMAIL_EXISTS,
                    "A user with this email already exists"
            );
        }
        if (category == ErrorCategory.BAD_REQUEST) {
            return new SellerAuthRegistrationException(
                    Reason.INVALID_INPUT,
                    "Registration details are invalid"
            );
        }
        log.warn("Account registration remote error code={} message={}", code, exception.getMessage());
        return new SellerAuthRegistrationException(
                Reason.UNAVAILABLE,
                "Authentication is temporarily unavailable"
        );
    }
}
