package com.grab.service.workflow.internal.adapter.inbound.http;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.service.contract.http.workflow.WorkflowNodeHttpResponse;
import com.grab.service.contract.http.workflow.WorkflowRuntimeHttpResponse;
import com.grab.service.workflow.internal.adapter.inbound.http.mapper.GetWorkflowRuntimeExecutionHttpMapper;
import com.grab.service.workflow.internal.adapter.inbound.http.mapper.ListWorkflowRuntimeNodesHttpMapper;
import com.grab.service.workflow.internal.error.WorkflowServiceException;
import com.grab.service.workflow.internal.model.WorkflowExecutionSummary;
import com.grab.service.workflow.internal.model.WorkflowNodeView;
import com.grab.service.workflow.internal.query.model.GetWorkflowRuntimeExecutionQuery;
import com.grab.service.workflow.internal.query.model.ListWorkflowRuntimeNodesQuery;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/internal/v1/workflows")
public class WorkflowRuntimeQueryHttpAdapter {

    private final QueryBus queryBus;
    private final GetWorkflowRuntimeExecutionHttpMapper getExecutionMapper;
    private final ListWorkflowRuntimeNodesHttpMapper listNodesMapper;

    public WorkflowRuntimeQueryHttpAdapter(
            @Qualifier("workflowQueryBus") QueryBus queryBus,
            GetWorkflowRuntimeExecutionHttpMapper getExecutionMapper,
            ListWorkflowRuntimeNodesHttpMapper listNodesMapper
    ) {
        this.queryBus = queryBus;
        this.getExecutionMapper = getExecutionMapper;
        this.listNodesMapper = listNodesMapper;
    }

    @GetMapping("/executions/{executionId}")
    public ResponseEntity<WorkflowRuntimeHttpResponse> getExecution(
            @PathVariable String executionId,
            @RequestParam(required = false) String callerScope
    ) {
        GetWorkflowRuntimeExecutionQuery query = getExecutionMapper.toQuery(executionId, callerScope);
        Optional<WorkflowExecutionSummary> result = WorkflowServiceException.translate(() -> queryBus.dispatch(query));
        if (result.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        WorkflowExecutionSummary summary = result.get();
        WorkflowRuntimeHttpResponse response = getExecutionMapper.toResponse(summary);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/executions/{executionId}/nodes")
    public ResponseEntity<List<WorkflowNodeHttpResponse>> listNodes(
            @PathVariable String executionId,
            @RequestParam(required = false) String callerScope
    ) {
        ListWorkflowRuntimeNodesQuery query = listNodesMapper.toQuery(executionId, callerScope);
        List<WorkflowNodeView> result = WorkflowServiceException.translate(() -> queryBus.dispatch(query));
        if (result == null) {
            return ResponseEntity.ok(Collections.emptyList());
        }
        List<WorkflowNodeHttpResponse> responses = result.stream()
                .map(listNodesMapper::toResponse)
                .toList();
        return ResponseEntity.ok(responses);
    }
}
