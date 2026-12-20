package com.grab.framework.exception;

import java.util.Map;

public sealed interface DownstreamServiceError extends MessageSource permits DownstreamServiceError.Unavailable {

    record Unavailable(String targetService) implements DownstreamServiceError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.INTERNAL;
        }

        @Override
        public String code() {
            return "shr.downstream.unavailable";
        }

        @Override
        public Map<String, Object> args() {
            return targetService == null ? Map.of() : Map.of("targetService", targetService);
        }
    }
}
