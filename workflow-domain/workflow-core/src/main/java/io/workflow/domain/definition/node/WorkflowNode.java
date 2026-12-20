package io.workflow.domain.definition.node;

import java.util.List;

public sealed interface WorkflowNode permits
        TaskNode,
        SequenceNode,
        ParallelNode,
        MapNode,
        WaitForSignalNode,
        DelayNode {

    String id();

    Class<?> inputType();

    Class<?> outputType();

    List<WorkflowNode> children();
}
