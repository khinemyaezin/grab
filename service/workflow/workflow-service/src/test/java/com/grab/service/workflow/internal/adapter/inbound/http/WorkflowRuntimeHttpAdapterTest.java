package com.grab.service.workflow.internal.adapter.inbound.http;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.Query;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.id.impl.CommonId;
import com.grab.framework.id.impl.UuidGenerator;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.workflow.StartWorkflowHttpRequest;
import com.grab.service.workflow.internal.model.StartResult;
import com.grab.service.workflow.internal.model.WorkflowExecutionSummary;
import com.grab.service.workflow.internal.adapter.inbound.http.mapper.CancelWorkflowHttpMapperImpl;
import com.grab.service.workflow.internal.adapter.inbound.http.mapper.GetWorkflowRuntimeExecutionHttpMapperImpl;
import com.grab.service.workflow.internal.adapter.inbound.http.mapper.ListWorkflowRuntimeHistoryHttpMapperImpl;
import com.grab.service.workflow.internal.adapter.inbound.http.mapper.ListWorkflowRuntimeIncidentsHttpMapperImpl;
import com.grab.service.workflow.internal.adapter.inbound.http.mapper.ListWorkflowRuntimeNodesHttpMapperImpl;
import com.grab.service.workflow.internal.adapter.inbound.http.mapper.RetryWorkflowIncidentHttpMapperImpl;
import com.grab.service.workflow.internal.adapter.inbound.http.mapper.StartWorkflowHttpMapperImpl;
import com.grab.service.workflow.internal.command.model.StartWorkflowRuntimeCommand;
import com.grab.service.workflow.internal.query.model.GetWorkflowRuntimeExecutionQuery;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.lang.reflect.Field;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class WorkflowRuntimeHttpAdapterTest {

    @Test
    void dispatchesWorkflowCommandsAndQueriesOnWorkflowBuses() {
        String execUuid = UUID.randomUUID().toString();
        Instant now = Instant.now();

        CommandBus commandBus = new CommandBus() {
            @Override
            @SuppressWarnings("unchecked")
            public <R> R dispatch(Command<R> command) {
                assertThat(command).isInstanceOf(StartWorkflowRuntimeCommand.class);
                return (R) new StartResult(new CommonId(execUuid), "order-flow", 1, "RUNNING", now);
            }
        };
        QueryBus queryBus = new QueryBus() {
            @Override
            @SuppressWarnings("unchecked")
            public <R> R dispatch(Query<R> query) {
                assertThat(query).isInstanceOf(GetWorkflowRuntimeExecutionQuery.class);
                return (R) Optional.of(new WorkflowExecutionSummary(
                        new CommonId(execUuid), "order-flow", 1, "RUNNING", false, now, now));
            }
        };

        var commandAdapter = new WorkflowRuntimeCommandHttpAdapter(
                commandBus,
                injectIdMapper(new StartWorkflowHttpMapperImpl()),
                injectIdMapper(new CancelWorkflowHttpMapperImpl()),
                injectIdMapper(new RetryWorkflowIncidentHttpMapperImpl()));
        var queryAdapter = new WorkflowRuntimeQueryHttpAdapter(
                queryBus,
                injectIdMapper(new GetWorkflowRuntimeExecutionHttpMapperImpl()),
                injectIdMapper(new ListWorkflowRuntimeNodesHttpMapperImpl()),
                injectIdMapper(new ListWorkflowRuntimeHistoryHttpMapperImpl()),
                injectIdMapper(new ListWorkflowRuntimeIncidentsHttpMapperImpl()));

        var started = commandAdapter.start(new StartWorkflowHttpRequest(
                "order-flow", 1, 1, "checkout", "{}", "idem-1"));
        assertThat(started.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(started.getBody()).isNotNull();
        assertThat(started.getBody().executionId()).isEqualTo(execUuid);

        var execution = queryAdapter.getExecution(execUuid, "checkout");
        assertThat(execution.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(execution.getBody()).isNotNull();
        assertThat(execution.getBody().definitionName()).isEqualTo("order-flow");
    }

    private <T> T injectIdMapper(T mapper) {
        IdMapper idMapper = new IdMapper(new UuidGenerator());
        Class<?> current = mapper.getClass();
        while (current != null) {
            for (Field field : current.getDeclaredFields()) {
                if (field.getType().equals(IdMapper.class)) {
                    try {
                        field.setAccessible(true);
                        field.set(mapper, idMapper);
                    } catch (IllegalAccessException e) {
                        throw new IllegalStateException(e);
                    }
                }
            }
            current = current.getSuperclass();
        }
        return mapper;
    }
}
