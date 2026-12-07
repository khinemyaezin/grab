package io.workflow.domain.definition.model;

import io.workflow.domain.core.identity.Workflow;
import io.workflow.domain.core.validation.WorkflowPreconditions;
import io.workflow.domain.definition.node.WorkflowNode;
import io.workflow.domain.definition.validation.WorkflowDefinitionValidator;

import java.util.Map;
import java.util.Objects;

public final class WorkflowDefinition<I, O> {

    private final Workflow identity;
    private final Class<I> inputType;
    private final Class<O> outputType;
    private final WorkflowNode root;
    private final String outputNodeId;
    private final Map<String, WorkflowNode> nodes;

    private WorkflowDefinition(
            Workflow identity,
            Class<I> inputType,
            Class<O> outputType,
            WorkflowNode root,
            String outputNodeId
    ) {
        this.identity = Objects.requireNonNull(identity, "identity");
        this.inputType = Objects.requireNonNull(inputType, "inputType");
        this.outputType = Objects.requireNonNull(outputType, "outputType");
        this.root = Objects.requireNonNull(root, "root");
        this.outputNodeId = WorkflowPreconditions.requireNonBlank(outputNodeId, "outputNodeId");
        this.nodes = WorkflowDefinitionValidator.validateAndIndex(inputType, outputType, root, this.outputNodeId);
    }

    public static <I, O> WorkflowDefinition<I, O> of(
            String name,
            int version,
            Class<I> inputType,
            Class<O> outputType,
            WorkflowNode root,
            String outputNodeId
    ) {
        Workflow identity = new Workflow(name, version, 1);
        return of(identity, inputType, outputType, root, outputNodeId);
    }

    public static <I, O> WorkflowDefinition<I, O> of(
            Workflow identity,
            Class<I> inputType,
            Class<O> outputType,
            WorkflowNode root,
            String outputNodeId
    ) {
        return new WorkflowDefinition<>(identity, inputType, outputType, root, outputNodeId);
    }

    public Workflow identity() {
        return identity;
    }

    public String name() {
        return identity.name();
    }

    public int version() {
        return identity.definitionVersion();
    }

    public Class<I> inputType() {
        return inputType;
    }

    public Class<O> outputType() {
        return outputType;
    }

    public WorkflowNode root() {
        return root;
    }

    public String outputNodeId() {
        return outputNodeId;
    }

    public Map<String, WorkflowNode> nodes() {
        return nodes;
    }
}
