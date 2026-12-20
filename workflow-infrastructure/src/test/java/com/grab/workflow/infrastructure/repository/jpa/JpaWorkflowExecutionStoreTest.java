package com.grab.workflow.infrastructure.repository.jpa;

import com.grab.workflow.infrastructure.adapter.JpaWorkflowExecutionStore;
import com.grab.workflow.infrastructure.adapter.JpaWorkflowStartReceiptStore;
import com.grab.workflow.infrastructure.entity.WorkflowExecutionEntity;
import com.grab.workflow.infrastructure.serialization.JacksonWorkflowPayloadCodec;
import io.workflow.domain.core.exception.WorkflowConcurrencyException;
import io.workflow.domain.core.identity.Workflow;
import io.workflow.domain.core.status.TimerPurpose;
import io.workflow.domain.core.status.WorkflowFailureClassification;
import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.core.status.WorkflowSignalOutcome;
import io.workflow.domain.definition.dsl.ParallelScope;
import io.workflow.domain.definition.dsl.WorkflowBuilder;
import io.workflow.domain.definition.model.StepContext;
import io.workflow.domain.definition.model.StepRef;
import io.workflow.domain.definition.model.WorkflowDefinition;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.engine.api.WorkflowTransitionEngine;
import io.workflow.domain.engine.api.WorkflowTransitionEngineFactory;
import io.workflow.domain.engine.message.WorkflowDispatch;
import io.workflow.domain.engine.message.WorkflowSignal;
import io.workflow.domain.engine.message.WorkflowTimer;
import io.workflow.domain.engine.message.WorkflowTimerIntent;
import io.workflow.domain.engine.state.NodeExecution;
import io.workflow.domain.engine.state.WorkflowTransition;
import io.workflow.domain.runtime.spi.persistence.WorkflowStoredExecution;
import io.workflow.domain.runtime.spi.receipt.WorkflowStartReceipt;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ContextConfiguration(classes = JpaWorkflowExecutionStoreTest.JpaTestConfig.class)
@Testcontainers(disabledWithoutDocker = true)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class JpaWorkflowExecutionStoreTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.datasource.driver-class-name", POSTGRES::getDriverClassName);
    }

    @Autowired
    private WorkflowExecutionJpaRepository executionRepository;

    @Autowired
    private WorkflowNodeExecutionJpaRepository nodeRepository;

    @Autowired
    private WorkflowStartReceiptJpaRepository startReceiptRepository;

    @Autowired
    private EntityManager entityManager;

    private static final WorkflowStepDescriptor<Reservation, Reservation, ReleaseUndo> WRITE =
            WorkflowStepDescriptor.compensable(
                    "owner.write",
                    Reservation.class,
                    Reservation.class,
                    "owner.reverse",
                    ReleaseUndo.class,
                    (req, res) -> new ReleaseUndo(res.name())
            );

    private static final WorkflowStepDescriptor<String, Reservation, ReleaseUndo> RESERVE =
            WorkflowStepDescriptor.compensable(
                    "reserve",
                    String.class,
                    Reservation.class,
                    "release",
                    ReleaseUndo.class,
                    (req, res) -> new ReleaseUndo(res.name())
            );

    private static final WorkflowStepDescriptor<String, Reservation, ReleaseUndo> PRICE =
            WorkflowStepDescriptor.compensable(
                    "price",
                    String.class,
                    Reservation.class,
                    "unprice",
                    ReleaseUndo.class,
                    (req, res) -> new ReleaseUndo(res.name())
            );

    private static final WorkflowStepDescriptor<List<Reservation>, String, ReleaseUndo> PUBLISH =
            WorkflowStepDescriptor.compensable(
                    "publish",
                    reservationListClass(),
                    String.class,
                    "unpublish",
                    ReleaseUndo.class,
                    (req, res) -> new ReleaseUndo(res)
            );

    @SuppressWarnings("unchecked")
    private static Class<List<Reservation>> reservationListClass() {
        return (Class<List<Reservation>>) (Class<?>) List.class;
    }

    @Test
    void restoresRetryAndOptimisticLockWithoutReevaluatingCompletedCallbacks() {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        AtomicInteger requests = new AtomicInteger();
        Workflow identity = new Workflow("typed-workflow", 1, 1);
        WorkflowBuilder<String> wf = WorkflowBuilder.create(identity, String.class);
        StepRef<Reservation> mapped = wf.map("prepare", Reservation.class, ctx -> new Reservation(ctx.input()));
        StepRef<Reservation> writtenRef = wf.step("write", WRITE).input(ctx -> {
            requests.incrementAndGet();
            return ctx.get(mapped);
        });
        WorkflowDefinition<String, Joined> definition = wf.returns(
                Joined.class,
                ctx -> new Joined(List.of(ctx.get(writtenRef)), ctx.input().length())
        );
        WorkflowTransitionEngine engine = WorkflowTransitionEngineFactory.create();

        WorkflowTransition issued = engine.start(definition, "typed-execution", "scope", 1, "sku", now);
        WorkflowDispatch original = issued.dispatches().getFirst();
        WorkflowSignal failure = new WorkflowSignal(
                "retry", "typed-execution", original.nodeId(), original.logicalOperationId(),
                original.attemptId(), original.attempt(), WorkflowPhase.FORWARD, WorkflowSignalOutcome.FAILED,
                null, WorkflowFailureClassification.RETRYABLE, null, null, 1, now
        );
        WorkflowTransition waiting = engine.accept(definition, issued.state(), failure, now);
        WorkflowTimerIntent retry = waiting.timers().stream()
                .filter(timer -> timer.purpose() == TimerPurpose.RETRY)
                .findFirst()
                .orElseThrow();
        JpaWorkflowExecutionStore store = new JpaWorkflowExecutionStore(
                executionRepository, nodeRepository, startReceiptRepository, new JacksonWorkflowPayloadCodec()
        );
        WorkflowStoredExecution created = store.create(
                new WorkflowStoredExecution("scope", 1, "typed-key", waiting.state(), now, now, 0)
        );
        JpaWorkflowStartReceiptStore receipts = new JpaWorkflowStartReceiptStore(startReceiptRepository, entityManager);
        receipts.insert(new WorkflowStartReceipt(
                "scope", "typed-key", "typed-workflow", 1, "typed-execution", now
        ));
        entityManager.flush();
        entityManager.clear();

        WorkflowStoredExecution restored = store.find("typed-execution", definition).orElseThrow();
        assertEquals(1, requests.get());
        WorkflowTimer due = new WorkflowTimer(
                retry.nodeId(), retry.logicalOperationId(), retry.purpose(),
                retry.generation(), retry.dueAt(), retry.phase()
        );
        WorkflowTransition retried = engine.onTimer(definition, restored.state(), due, retry.dueAt());
        WorkflowDispatch dispatch = retried.dispatches().getFirst();
        assertEquals(original.input(), dispatch.input());
        assertEquals(1, requests.get());

        Reservation written = new Reservation("assigned");
        WorkflowSignal success = new WorkflowSignal(
                "success", "typed-execution", dispatch.nodeId(), dispatch.logicalOperationId(),
                dispatch.attemptId(), dispatch.attempt(), WorkflowPhase.FORWARD, WorkflowSignalOutcome.SUCCEEDED,
                written, WorkflowFailureClassification.UNCLASSIFIED, null, null, 1, now
        );
        WorkflowTransition finished = engine.accept(definition, retried.state(), success, now);
        store.save(new WorkflowStoredExecution("scope", 1, "typed-key", finished.state(), now, now, restored.version()));
        entityManager.flush();
        entityManager.clear();

        assertThrows(WorkflowConcurrencyException.class, () -> store.save(created));

        WorkflowStoredExecution result = store.find("typed-execution", definition).orElseThrow();
        assertEquals(new Joined(List.of(written), 3), result.state().result());
        assertEquals(1, requests.get());
    }

    @Test
    void persistsAndRestoresCompactCompensationPayloadAfterFailure() {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        WorkflowTransitionEngine engine = WorkflowTransitionEngineFactory.create();
        Workflow identity = new Workflow("nested", 1, 1);
        WorkflowBuilder<String> wf = WorkflowBuilder.create(identity, String.class);
        ParallelScope<String> wave = wf.parallel("wave-1");
        StepRef<Reservation> first = wave.step("first", RESERVE).input(StepContext::input);
        StepRef<Reservation> second = wave.step("second", PRICE).input(StepContext::input);
        StepRef<String> published = wf.step("next", PUBLISH).input(ctx -> List.of(ctx.get(first), ctx.get(second)));
        WorkflowDefinition<String, String> definition = wf.returns(String.class, ctx -> ctx.get(published));

        WorkflowTransition started = engine.start(definition, "nested-execution", "scope", 1, "sku", now);
        WorkflowDispatch firstDispatch = started.dispatches().getFirst();
        WorkflowDispatch secondDispatch = started.dispatches().getLast();
        Reservation boxed = new Reservation("box");
        Reservation wrapped = new Reservation("wrap");
        WorkflowTransition one = engine.accept(definition, started.state(), outcome(firstDispatch, boxed, now), now);
        WorkflowTransition two = engine.accept(definition, one.state(), outcome(secondDispatch, wrapped, now), now);
        WorkflowDispatch nextDispatch = two.dispatches().getFirst();
        WorkflowSignal failure = new WorkflowSignal(
                "failure", "nested-execution", "next", nextDispatch.logicalOperationId(),
                nextDispatch.attemptId(), 1, WorkflowPhase.FORWARD, WorkflowSignalOutcome.FAILED,
                null, WorkflowFailureClassification.NON_RETRYABLE, "ERR", "fatal", 1, now
        );
        WorkflowTransition compensating = engine.accept(definition, two.state(), failure, now);

        JpaWorkflowExecutionStore store = new JpaWorkflowExecutionStore(
                executionRepository, nodeRepository, startReceiptRepository, new JacksonWorkflowPayloadCodec()
        );
        store.create(new WorkflowStoredExecution("scope", 1, "nested-key", compensating.state(), now, now, 0));
        JpaWorkflowStartReceiptStore receipts = new JpaWorkflowStartReceiptStore(startReceiptRepository, entityManager);
        receipts.insert(new WorkflowStartReceipt(
                "scope", "nested-key", "nested", 1, "nested-execution", now
        ));
        entityManager.flush();
        entityManager.clear();

        WorkflowStoredExecution withCompensation = store.find("nested-execution", definition).orElseThrow();
        NodeExecution compNode = withCompensation.state().compensationNodes().get("comp:first");
        ReleaseUndo undo = assertInstanceOf(ReleaseUndo.class, compNode.input());
        assertEquals("box", undo.name());
    }

    private WorkflowSignal outcome(WorkflowDispatch dispatch, Reservation payload, Instant now) {
        return new WorkflowSignal(
                "message-" + dispatch.nodeId(), "nested-execution", dispatch.nodeId(),
                dispatch.logicalOperationId(), dispatch.attemptId(), dispatch.attempt(),
                dispatch.phase(), WorkflowSignalOutcome.SUCCEEDED, payload,
                WorkflowFailureClassification.UNCLASSIFIED, null, null, 1, now
        );
    }

    public record Reservation(String name) {
    }

    public record ReleaseUndo(String name) {
    }

    public record Joined(List<Reservation> reservations, int length) {
    }

    @SpringBootConfiguration(proxyBeanMethods = false)
    @EnableJpaRepositories(basePackageClasses = WorkflowExecutionJpaRepository.class)
    @EntityScan(basePackageClasses = WorkflowExecutionEntity.class)
    static class JpaTestConfig {
    }
}
