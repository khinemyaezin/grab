package com.grab.service.merchandising.internal.error;

import com.grab.framework.exception.DomainException;

import java.util.Objects;

public final class MerchandisingWorkflowException extends DomainException {

    private MerchandisingWorkflowException(MerchandisingWorkflowError error, String message) {
        super(error, message);
    }

    public static void requireMatchingScope(String moduleName, String callerScope, String merchantId) {
        if (!Objects.equals(callerScope, merchantId)) {
            MerchandisingWorkflowError.ScopeMismatch error = new MerchandisingWorkflowError.ScopeMismatch(moduleName);
            String message = "Workflow callerScope does not match " + moduleName + " merchantId";
            throw new MerchandisingWorkflowException(error, message);
        }
    }
}
