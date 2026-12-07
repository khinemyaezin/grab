package com.grab.service.merchandising.internal.error;

import com.grab.framework.exception.ErrorCategory;
import com.grab.framework.exception.MessageSource;

import java.util.Map;

public sealed interface MerchandisingWorkflowError extends MessageSource permits
        MerchandisingWorkflowError.ScopeMismatch {

    record ScopeMismatch(String moduleName) implements MerchandisingWorkflowError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.FORBIDDEN;
        }

        @Override
        public String code() {
            return "merchandising.workflow.scope_mismatch";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of("module", moduleName);
        }
    }
}
