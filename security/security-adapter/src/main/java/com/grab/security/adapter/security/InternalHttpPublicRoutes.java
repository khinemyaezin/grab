package com.grab.security.adapter.security;

import java.util.List;
import java.util.Objects;

public record InternalHttpPublicRoutes(List<String> patterns) {

    public InternalHttpPublicRoutes {
        Objects.requireNonNull(patterns, "patterns are required");
        patterns = List.copyOf(patterns);
    }

    public static InternalHttpPublicRoutes of(String... patterns) {
        Objects.requireNonNull(patterns, "patterns are required");
        List<String> list = List.of(patterns);
        return new InternalHttpPublicRoutes(list);
    }
}
