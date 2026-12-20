package com.grab.service.sellerbff.port.outbound;

public interface SellerAuthOutboundPort {
    SellerUserRegistrationResult registerUser(String email, String password);

    record SellerUserRegistrationResult(
            String id,
            String email,
            String status,
            String createdAt
    ) {}

    final class SellerAuthRegistrationException extends RuntimeException {
        public enum Reason {
            UNAVAILABLE,
            EMAIL_EXISTS,
            INVALID_INPUT
        }

        private final Reason reason;

        public SellerAuthRegistrationException(Reason reason, String message) {
            super(message);
            this.reason = reason;
        }

        public Reason reason() {
            return reason;
        }
    }
}
