package io.workflow.domain.runtime.registry;

import io.workflow.domain.core.exception.WorkflowDefinitionException;
import io.workflow.domain.core.identity.WorkflowDefinitionKey;
import io.workflow.domain.core.identity.Workflow;
import io.workflow.domain.definition.model.WorkflowDefinition;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class InMemoryWorkflowDefinitionRegistry implements
        WorkflowDefinitionCatalog,
        WorkflowDefinitionRegistrar,
        WorkflowStartValidator {

    private final Map<WorkflowDefinitionKey, WorkflowDefinition<?, ?>> definitions = new LinkedHashMap<>();
    private final Map<Workflow, WorkflowDefinitionProvider<?, ?>> providers = new LinkedHashMap<>();

    @Override
    public void register(WorkflowDefinitionProvider<?, ?> provider) {
        Objects.requireNonNull(provider, "provider");
        WorkflowDefinition<?, ?> definition = provider.definition();
        if (!definition.identity().equals(provider.identity())) {
            throw new WorkflowDefinitionException("Workflow provider identity differs from its definition");
        }
        register(definition);
        providers.put(definition.identity(), provider);
    }

    @Override
    public void register(WorkflowDefinition<?, ?> definition) {
        Objects.requireNonNull(definition, "definition");
        WorkflowDefinitionKey key = definition.identity().definitionKey();
        if (definitions.putIfAbsent(key, definition) != null) {
            throw new WorkflowDefinitionException("Workflow definition is already registered: " + key);
        }
    }

    @Override
    public void validateStart(WorkflowDefinition<?, ?> definition, String callerScope, Object input) {
        Objects.requireNonNull(definition, "definition");
        WorkflowDefinitionProvider<?, ?> provider = providers.get(definition.identity());
        if (provider != null) {
            validateStartTyped(provider, callerScope, input);
        }
    }

    @Override
    public Optional<WorkflowDefinition<?, ?>> find(String name, int version) {
        return Optional.ofNullable(definitions.get(new WorkflowDefinitionKey(name, version)));
    }

    @Override
    public WorkflowDefinition<?, ?> require(String name, int version) {
        return find(name, version).orElseThrow(() ->
                new WorkflowDefinitionException("Workflow definition is not registered: " + name + " v" + version)
        );
    }

    @Override
    public Map<WorkflowDefinitionKey, WorkflowDefinition<?, ?>> definitions() {
        return Map.copyOf(definitions);
    }

    private static <I> void validateStartTyped(WorkflowDefinitionProvider<I, ?> provider, String callerScope, Object input) {
        Class<I> inputType = provider.definition().inputType();
        I typed = inputType.cast(input);
        provider.validateStart(callerScope, typed);
    }
}
