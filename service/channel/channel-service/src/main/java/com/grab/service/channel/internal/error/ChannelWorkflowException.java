package com.grab.service.channel.internal.error;

import com.grab.framework.exception.DomainException;

import java.util.Objects;

public final class ChannelWorkflowException extends DomainException {

    public ChannelWorkflowException(ChannelWorkflowError error, String message) {
        super(error, message);
    }

    public static void requireMatchingScope(String moduleName, String callerScope, String merchantId) {
        boolean matches = Objects.equals(callerScope, merchantId);
        if (!matches) {
            ChannelWorkflowError.ScopeMismatch error = new ChannelWorkflowError.ScopeMismatch(moduleName);
            String message = "Workflow callerScope does not match " + moduleName + " merchantId";
            throw new ChannelWorkflowException(error, message);
        }
    }
}
