package com.grab.service.channel.internal.error;

import com.grab.framework.exception.ErrorCategory;
import com.grab.framework.exception.MessageSource;

import java.util.Map;

public sealed interface ChannelWorkflowError extends MessageSource permits ChannelWorkflowError.ScopeMismatch {

    record ScopeMismatch(String moduleName) implements ChannelWorkflowError {

        @Override
        public ErrorCategory kind() {
            return ErrorCategory.FORBIDDEN;
        }

        @Override
        public String code() {
            return "channel.workflow.scope_mismatch";
        }

        @Override
        public Map<String, Object> args() {
            String safeModule = moduleName == null ? "" : moduleName;
            return Map.of("module", safeModule);
        }
    }
}
