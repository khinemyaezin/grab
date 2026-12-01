package com.grab.framework.exception;

import java.util.Collections;
import java.util.Map;

public record RemoteErrorSource(
        ErrorCategory kind,
        String code,
        Map<String, Object> args
) implements MessageSource {

    public RemoteErrorSource {
        kind = kind == null ? ErrorCategory.INTERNAL : kind;
        code = code == null || code.isBlank() ? "shr.downstream.error" : code;
        args = args == null ? Collections.emptyMap() : Map.copyOf(args);
    }
}
