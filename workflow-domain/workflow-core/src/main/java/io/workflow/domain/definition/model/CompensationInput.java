package io.workflow.domain.definition.model;

import java.util.Objects;

public record CompensationInput<I, O>(I input, O output) {

    public CompensationInput {
        input = Objects.requireNonNull(input, "input");
        output = Objects.requireNonNull(output, "output");
    }
}
