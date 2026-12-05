package com.grab.service.workflow.internal.config;

import com.grab.framework.cqrs.command.Command;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.exception.DomainException;
import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.id.impl.UuidGenerator;
import com.grab.framework.workflow.TimerPurpose;
import com.grab.framework.workflow.WorkflowCodecUnavailableException;
import com.grab.framework.workflow.WorkflowDefinition;
import com.grab.framework.workflow.WorkflowDefinitionProvider;
import com.grab.framework.workflow.WorkflowDefinitionRegistry;
import com.grab.framework.workflow.WorkflowDispatchPublisher;
import com.grab.framework.workflow.WorkflowDsl;
import com.grab.framework.workflow.WorkflowExecutionStore;
import com.grab.framework.workflow.WorkflowFingerprint;
import com.grab.framework.workflow.WorkflowFingerprintValue;
import com.grab.framework.workflow.WorkflowFlow;
import com.grab.framework.workflow.WorkflowHistoryStore;
import com.grab.framework.workflow.WorkflowIdentity;
import com.grab.framework.workflow.WorkflowPayloadCodec;
import com.grab.framework.workflow.WorkflowPhase;
import com.grab.framework.workflow.WorkflowRuntime;
import com.grab.framework.workflow.WorkflowSignalReceiptStore;
import com.grab.framework.workflow.WorkflowStartReceiptStore;
import com.grab.framework.workflow.WorkflowStep;
import com.grab.framework.workflow.WorkflowTimer;
import com.grab.framework.workflow.WorkflowTimerClaim;
import com.grab.framework.workflow.WorkflowTimerScheduler;
import com.grab.framework.workflow.WorkflowTransitionEngine;
import com.grab.service.workflow.internal.adapter.inbound.http.exception.InternalHttpExceptionHandler;
import com.grab.service.workflow.internal.adapter.inbound.scheduling.WorkflowTimerWorker;
import com.grab.service.workflow.internal.command.model.ClaimDueWorkflowTimerCommand;
import com.grab.service.workflow.internal.command.model.ProcessWorkflowTimerCommand;
import com.grab.service.workflow.internal.error.WorkflowServiceException;
import com.grab.service.workflow.internal.model.StartMessage;
import com.grab.service.workflow.internal.service.StartWorkflowService;
import com.grab.workflow.infrastructure.serialization.JacksonWorkflowPayloadCodec;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.springframework.beans.factory.ObjectProvider;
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
    void registersDiscoveredDefinitionProvidersAndValidatesPayloadCodec() {
        WorkflowConfiguration configuration = new WorkflowConfiguration();
        WorkflowPayloadCodec codec = new JacksonWorkflowPayloadCodec();
        WorkflowDefinitionProvider<SampleInput, SampleInput> validProvider = new SampleProvider(2);
        ObjectProvider<WorkflowDefinitionProvider<?, ?>> objectProvider = providerOf(validProvider);

        WorkflowDefinitionRegistry registry = configuration.workflowDefinitionRegistry(objectProvider, codec);

        assertThat(registry.find("sample-flow", 1)).isPresent();

        WorkflowDefinitionProvider<SampleInput, SampleInput> unsupportedProvider = new SampleProvider(99);
        ObjectProvider<WorkflowDefinitionProvider<?, ?>> invalidObjectProvider = providerOf(unsupportedProvider);

        assertThatThrownBy(() -> configuration.workflowDefinitionRegistry(invalidObjectProvider, codec))
                .isInstanceOf(WorkflowCodecUnavailableException.class);
    }

    @Test
    void startWorkflowServiceInvokesProviderValidateStartPolicy() {
        WorkflowConfiguration configuration = new WorkflowConfiguration();
        WorkflowPayloadCodec codec = new JacksonWorkflowPayloadCodec();
        WorkflowDefinitionRegistry registry = configuration.workflowDefinitionRegistry(
                providerOf(new SampleProvider(2)),
                codec
        );
        WorkflowRuntime runtime = new WorkflowRuntime(
                registry,
                new WorkflowTransitionEngine(mockFingerprint()),
                mock(WorkflowExecutionStore.class),
                mock(WorkflowStartReceiptStore.class),
                mock(WorkflowSignalReceiptStore.class),
                mock(WorkflowHistoryStore.class),
                mock(WorkflowDispatchPublisher.class),
                mock(WorkflowTimerScheduler.class),
                mockFingerprint()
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
                2,
                "other-merchant",
                "{\"merchantId\":\"merchant-1\"}",
                "idem-1"
        );

        assertThatThrownBy(() -> service.execute(mismatchedScope))
                .isInstanceOf(SecurityException.class)
                .hasMessageContaining("callerScope");
    }

    @Test
    void mapsSecurityExceptionToForbiddenProblemDetail() {
        InternalHttpExceptionHandler handler = new InternalHttpExceptionHandler();
        assertThatThrownBy(() -> WorkflowServiceException.translate(() -> {
            throw new SecurityException("Scope denied");
        })).isInstanceOf(WorkflowServiceException.class);

        try {
            WorkflowServiceException.translate(() -> {
                throw new SecurityException("Scope denied");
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
                1L,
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

    private static WorkflowFingerprint mockFingerprint() {
        WorkflowFingerprint fingerprint = mock(WorkflowFingerprint.class);
        Mockito.when(fingerprint.start(
                ArgumentMatchers.anyString(),
                ArgumentMatchers.anyInt(),
                ArgumentMatchers.anyInt(),
                ArgumentMatchers.any()
        )).thenReturn(new WorkflowFingerprintValue(2, "digest"));
        return fingerprint;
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

    public record SampleInput(Id merchantId) {
    }

    private static final class SampleProvider implements WorkflowDefinitionProvider<SampleInput, SampleInput> {

        private final WorkflowIdentity identity;
        private final WorkflowDefinition<SampleInput, SampleInput> definition;

        private SampleProvider(int payloadVersion) {
            this.identity = new WorkflowIdentity("sample-flow", 1, payloadVersion);
            WorkflowStep<SampleInput, SampleInput> step = WorkflowDsl.map(
                    "identity",
                    SampleInput.class,
                    SampleInput.class,
                    input -> input
            );
            WorkflowFlow<SampleInput, SampleInput> flow = WorkflowDsl.flow(SampleInput.class).then(step);
            this.definition = flow.build(identity, "sample-root");
        }

        @Override
        public WorkflowIdentity identity() {
            return identity;
        }

        @Override
        public WorkflowDefinition<SampleInput, SampleInput> definition() {
            return definition;
        }

        @Override
        public void validateStart(String callerScope, SampleInput input) {
            if (input == null || input.merchantId() == null || !input.merchantId().getValue().equals(callerScope)) {
                throw new SecurityException("Workflow callerScope does not match merchantId");
            }
        }
    }
}
