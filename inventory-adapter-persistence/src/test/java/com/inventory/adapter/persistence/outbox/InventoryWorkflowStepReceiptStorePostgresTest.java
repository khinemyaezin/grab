package com.inventory.adapter.persistence.outbox;

import com.grab.workflow.infrastructure.participant.JpaWorkflowStepReceiptStore;
import com.inventory.adapter.persistence.repository.jpa.config.PostgreSqlTestContainer;
import io.workflow.domain.core.status.WorkflowFailureClassification;
import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.core.status.WorkflowSignalOutcome;
import io.workflow.domain.participant.receipt.WorkflowStepReceipt;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.ContextConfiguration;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(excludeAutoConfiguration = JpaRepositoriesAutoConfiguration.class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ContextConfiguration(classes = InventoryWorkflowStepReceiptStorePostgresTest.TestConfig.class)
class InventoryWorkflowStepReceiptStorePostgresTest extends PostgreSqlTestContainer {

    private static final Instant NOW = Instant.parse("2026-12-07T10:00:00Z");

    @PersistenceContext
    private EntityManager entityManager;

    private JpaWorkflowStepReceiptStore<InventoryWorkflowStepReceiptEntity> store;

    @BeforeEach
    void setUp() {
        store = new JpaWorkflowStepReceiptStore<>(
                entityManager,
                InventoryWorkflowStepReceiptEntity.class,
                InventoryWorkflowStepReceiptEntity::from
        );
    }

    @Test
    void saveIfAbsent_newAndDuplicateLogicalOperation_insertsOnceAndFindsReceipt() {
        WorkflowStepReceipt receipt = receipt("inventory-op-1", NOW);

        boolean firstInsert = store.saveIfAbsent(receipt);
        entityManager.clear();
        boolean duplicateInsert = store.saveIfAbsent(receipt);
        Optional<WorkflowStepReceipt> loaded = store.findByLogicalOperationId("inventory-op-1");

        assertThat(firstInsert).isTrue();
        assertThat(duplicateInsert).isFalse();
        assertThat(loaded).isPresent();
        WorkflowStepReceipt found = loaded.get();
        assertThat(found.operation()).isEqualTo("inventory.create-items");
        assertThat(found.payloadJson()).isEqualTo("{\"pairs\":[]}");
    }

    @Test
    void deleteRecordedBefore_expiredAndFreshReceipts_removesExpiredInBoundedBatches() {
        Instant expiredTime = NOW.minusSeconds(3600);
        store.saveIfAbsent(receipt("inventory-old-1", expiredTime));
        store.saveIfAbsent(receipt("inventory-old-2", expiredTime.plusSeconds(1)));
        store.saveIfAbsent(receipt("inventory-old-3", expiredTime.plusSeconds(2)));
        store.saveIfAbsent(receipt("inventory-fresh-1", NOW));
        entityManager.clear();

        Instant cutoff = NOW.minusSeconds(60);
        int firstBatch = store.deleteRecordedBefore(cutoff, 2);
        int secondBatch = store.deleteRecordedBefore(cutoff, 2);
        int thirdBatch = store.deleteRecordedBefore(cutoff, 2);
        entityManager.clear();

        assertThat(firstBatch).isEqualTo(2);
        assertThat(secondBatch).isEqualTo(1);
        assertThat(thirdBatch).isZero();
        Optional<WorkflowStepReceipt> fresh = store.findByLogicalOperationId("inventory-fresh-1");
        assertThat(fresh).isPresent();
    }

    private static WorkflowStepReceipt receipt(String logicalOperationId, Instant recordedAt) {
        return new WorkflowStepReceipt(
                logicalOperationId,
                "inventory.create-items",
                WorkflowPhase.FORWARD,
                WorkflowSignalOutcome.SUCCEEDED,
                "{\"pairs\":[]}",
                WorkflowFailureClassification.UNCLASSIFIED,
                null,
                null,
                recordedAt
        );
    }

    @Configuration
    @EnableAutoConfiguration
    @EntityScan(basePackageClasses = InventoryWorkflowStepReceiptEntity.class)
    static class TestConfig {
    }
}
