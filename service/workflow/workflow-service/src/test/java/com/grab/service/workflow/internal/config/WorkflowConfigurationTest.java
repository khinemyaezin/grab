package com.grab.service.workflow.internal.config;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.exception.DomainException;
import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.id.impl.UuidGenerator;
import com.grab.service.workflow.internal.adapter.inbound.http.exception.InternalHttpExceptionHandler;
import com.grab.service.workflow.internal.adapter.inbound.scheduling.WorkflowTimerWorker;
import com.grab.service.workflow.internal.adapter.outbound.notification.WorkflowTerminalNotificationMapper;
import com.grab.service.workflow.internal.command.model.ClaimDueWorkflowTimerCommand;
import com.grab.service.workflow.internal.command.model.ProcessWorkflowTimerCommand;
import com.grab.service.workflow.internal.error.WorkflowServiceException;
import com.grab.service.workflow.internal.model.StartMessage;
import com.grab.service.workflow.internal.service.StartWorkflowService;
import com.grab.workflow.infrastructure.serialization.JacksonWorkflowPayloadCodec;
import io.workflow.domain.core.exception.WorkflowAuthorizationException;
import io.workflow.domain.core.identity.Workflow;
import io.workflow.domain.core.status.TimerPurpose;
import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.definition.dsl.WorkflowBuilder;
import io.workflow.domain.definition.model.StepContext;
import io.workflow.domain.definition.model.WorkflowDefinition;
import io.workflow.domain.engine.message.WorkflowTimer;
import io.workflow.domain.runtime.registry.InMemoryWorkflowDefinitionRegistry;
import io.workflow.domain.runtime.registry.WorkflowDefinitionProvider;
import io.workflow.domain.runtime.service.DefaultWorkflowRuntime;
import io.workflow.domain.runtime.spi.dispatch.WorkflowDispatchPublisher;
import io.workflow.domain.runtime.spi.persistence.WorkflowExecutionMetadataReader;
import io.workflow.domain.runtime.spi.persistence.WorkflowExecutionRepository;
import io.workflow.domain.runtime.spi.receipt.WorkflowSignalReceiptStore;
import io.workflow.domain.runtime.spi.receipt.WorkflowStartReceiptStore;
import io.workflow.domain.runtime.spi.timer.WorkflowTimerClaim;
import io.workflow.domain.runtime.spi.timer.WorkflowTimerScheduler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class WorkflowConfigurationTest {

    @Test
    void registersDiscoveredDefinitionProviders() {
        WorkflowConfiguration configuration = new WorkflowConfiguration();
        WorkflowDefinitionProvider<SampleInput, SampleInput> validProvider = new SampleProvider(1);
        ObjectProvider<WorkflowDefinitionProvider<?, ?>> objectProvider = providerOf(validProvider);

        InMemoryWorkflowDefinitionRegistry registry = configuration.workflowDefinitionRegistry(objectProvider);

        assertThat(registry.find("sample-flow", 1)).isPresent();
    }

    @Test
    void startWorkflowServiceInvokesProviderValidateStartPolicy() {
        WorkflowConfiguration configuration = new WorkflowConfiguration();
        JacksonWorkflowPayloadCodec codec = new JacksonWorkflowPayloadCodec();
        InMemoryWorkflowDefinitionRegistry registry = configuration.workflowDefinitionRegistry(
                providerOf(new SampleProvider(1))
        );
        ObjectProvider<WorkflowTerminalNotificationMapper<?>> mappersProvider = emptyMappersProvider();
        DefaultWorkflowRuntime runtime = configuration.workflowRuntime(
                registry,
                registry,
                mock(WorkflowExecutionRepository.class),
                mock(WorkflowExecutionMetadataReader.class),
                mock(WorkflowStartReceiptStore.class),
                mock(WorkflowSignalReceiptStore.class),
                mock(WorkflowDispatchPublisher.class),
                mock(WorkflowTimerScheduler.class),
                mock(ApplicationEventPublisher.class),
                mappersProvider
        );
        IdGenerator idGenerator = new UuidGenerator();
        Clock clock = Clock.fixed(Instant.parse("2026-12-05T00:00:00Z"), ZoneOffset.UTC);
        StartWorkflowService service = new StartWorkflowService(
                runtime,
                registry,
                codec,
                idGenerator,
                clock,
                true
        );

        StartMessage mismatchedScope = new StartMessage(
                "sample-flow",
                1,
                1,
                "other-merchant",
                "{\"merchantId\":\"merchant-1\"}",
                "idem-1"
        );

        assertThatThrownBy(() -> service.execute(mismatchedScope))
                .isInstanceOf(WorkflowAuthorizationException.class)
                .hasMessageContaining("callerScope");
    }

    @Test
    void mapsAuthorizationAndSecurityExceptionsToForbiddenProblemDetail() {
        InternalHttpExceptionHandler handler = new InternalHttpExceptionHandler();
        assertThatThrownBy(() -> WorkflowServiceException.translate(() -> {
            throw new WorkflowAuthorizationException("Scope denied");
        })).isInstanceOf(WorkflowServiceException.class);

        try {
            WorkflowServiceException.translate(() -> {
                throw new WorkflowAuthorizationException("Scope denied");
            });
        } catch (DomainException exception) {
            ResponseEntity<ProblemDetail> response = handler.handleDomainException(exception);
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
            assertThat(response.getBody()).isNotNull();
            assertThat(response.getBody().getProperties()).containsEntry("code", "workflow.service.access.forbidden");
        }
    }

    @Test
    void workflowTimerWorkerDispatchesClaimAndProcessCommandsOnCommandBus() {
        List<Command<?>> dispatched = new ArrayList<>();
        WorkflowTimer timer = new WorkflowTimer(
                "node-1",
                "op-1",
                TimerPurpose.DEADLINE,
                1,
                Instant.parse("2026-12-05T00:00:00Z"),
                WorkflowPhase.FORWARD
        );
        WorkflowTimerClaim timerClaim = new WorkflowTimerClaim(
                "1",
                "exec-1",
                timer,
                "claim-1",
                Instant.parse("2026-12-05T00:01:00Z")
        );
        CommandBus commandBus = new CommandBus() {
            private boolean claimed;

            @Override
            @SuppressWarnings("unchecked")
            public <R> R dispatch(Command<R> command) {
                dispatched.add(command);
                if (command instanceof ClaimDueWorkflowTimerCommand) {
                    if (!claimed) {
                        claimed = true;
                        return (R) Optional.of(timerClaim);
                    }
                    return (R) Optional.empty();
                }
                if (command instanceof ProcessWorkflowTimerCommand) {
                    return null;
                }
                throw new AssertionError("Unexpected command: " + command);
            }
        };

        WorkflowTimerWorker worker = new WorkflowTimerWorker(commandBus);
        worker.poll();

        assertThat(dispatched).hasSize(3);
        assertThat(dispatched.get(0)).isInstanceOf(ClaimDueWorkflowTimerCommand.class);
        assertThat(dispatched.get(1)).isInstanceOf(ProcessWorkflowTimerCommand.class);
        assertThat(dispatched.get(2)).isInstanceOf(ClaimDueWorkflowTimerCommand.class);
    }

    private static ObjectProvider<WorkflowDefinitionProvider<?, ?>> providerOf(
            WorkflowDefinitionProvider<?, ?> provider
    ) {
        return new ObjectProvider<>() {
            @Override
            public WorkflowDefinitionProvider<?, ?> getObject(Object... args) {
                return provider;
            }

            @Override
            public WorkflowDefinitionProvider<?, ?> getIfAvailable() {
                return provider;
            }

            @Override
            public WorkflowDefinitionProvider<?, ?> getIfUnique() {
                return provider;
            }

            @Override
            public WorkflowDefinitionProvider<?, ?> getObject() {
                return provider;
            }

            @Override
            public Stream<WorkflowDefinitionProvider<?, ?>> orderedStream() {
                return Stream.of(provider);
            }
        };
    }

    private static ObjectProvider<WorkflowTerminalNotificationMapper<?>> emptyMappersProvider() {
        return new ObjectProvider<>() {
            @Override
            public WorkflowTerminalNotificationMapper<?> getObject(Object... args) {
                throw new UnsupportedOperationException();
            }

            @Override
            public WorkflowTerminalNotificationMapper<?> getIfAvailable() {
                return null;
            }

            @Override
            public WorkflowTerminalNotificationMapper<?> getIfUnique() {
                return null;
            }

            @Override
            public WorkflowTerminalNotificationMapper<?> getObject() {
                throw new UnsupportedOperationException();
            }

            @Override
            public Stream<WorkflowTerminalNotificationMapper<?>> orderedStream() {
                return Stream.empty();
            }
        };
    }

    public record SampleInput(Id merchantId) {
    }

    private static final class SampleProvider implements WorkflowDefinitionProvider<SampleInput, SampleInput> {

        private final Workflow identity;
        private final WorkflowDefinition<SampleInput, SampleInput> definition;

        private SampleProvider(int payloadVersion) {
            this.identity = new Workflow("sample-flow", 1, payloadVersion);
            WorkflowBuilder<SampleInput> builder = WorkflowBuilder.create(identity, SampleInput.class);
            this.definition = builder.returns(SampleInput.class, StepContext::input);
        }

        @Override
        public Workflow identity() {
            return identity;
        }

        @Override
        public WorkflowDefinition<SampleInput, SampleInput> definition() {
            return definition;
        }

        @Override
        public void validateStart(String callerScope, SampleInput input) {
            if (input == null || input.merchantId() == null || !input.merchantId().getValue().equals(callerScope)) {
                throw new WorkflowAuthorizationException("Workflow callerScope does not match merchantId");
            }
        }
    }
}
