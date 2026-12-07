package io.workflow.domain.definition.dsl;

public interface WorkflowHookContributor<I> {

    String workflowName();

    String hookName();

    default int order() {
        return 0;
    }

    void contribute(SequentialScope<I> hookScope);
}
