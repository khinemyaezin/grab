package com.catalog.adapter.persistence.outbox;

import com.catalog.adapter.persistence.repository.config.PostgreSqlTestContainer;
import com.grab.workflow.infrastructure.participant.JpaWorkflowStepReceiptStore;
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
@ContextConfiguration(classes = CatalogWorkflowStepReceiptStorePostgresTest.TestConfig.class)
class CatalogWorkflowStepReceiptStorePostgresTest extends PostgreSqlTestContainer {

    private static final Instant NOW = Instant.parse("2026-12-07T10:00:00Z");

    @PersistenceContext
    private EntityManager entityManager;

    private JpaWorkflowStepReceiptStore<CatalogWorkflowStepReceiptEntity> store;

    @BeforeEach
    void setUp() {
        store = new JpaWorkflowStepReceiptStore<>(
                entityManager,
                CatalogWorkflowStepReceiptEntity.class,
                CatalogWorkflowStepReceiptEntity::from
        );
    }

    @Test
    void saveIfAbsent_newAndDuplicateLogicalOperation_insertsOnceAndFindsReceipt() {
        WorkflowStepReceipt receipt = receipt("catalog-op-1", NOW);

        boolean firstInsert = store.saveIfAbsent(receipt);
        entityManager.clear();
        boolean duplicateInsert = store.saveIfAbsent(receipt);
        Optional<WorkflowStepReceipt> loaded = store.findByLogicalOperationId("catalog-op-1");

        assertThat(firstInsert).isTrue();
        assertThat(duplicateInsert).isFalse();
        assertThat(loaded).isPresent();
        WorkflowStepReceipt found = loaded.get();
        assertThat(found.operation()).isEqualTo("catalog.create-product-set");
        assertThat(found.payloadJson()).isEqualTo("{\"productId\":\"prod-1\"}");
    }

    @Test
    void deleteRecordedBefore_expiredAndFreshReceipts_removesExpiredInBoundedBatches() {
        Instant expiredTime = NOW.minusSeconds(3600);
        store.saveIfAbsent(receipt("catalog-old-1", expiredTime));
        store.saveIfAbsent(receipt("catalog-old-2", expiredTime.plusSeconds(1)));
        store.saveIfAbsent(receipt("catalog-old-3", expiredTime.plusSeconds(2)));
        store.saveIfAbsent(receipt("catalog-fresh-1", NOW));
        entityManager.clear();

        Instant cutoff = NOW.minusSeconds(60);
        int firstBatch = store.deleteRecordedBefore(cutoff, 2);
        int secondBatch = store.deleteRecordedBefore(cutoff, 2);
        int thirdBatch = store.deleteRecordedBefore(cutoff, 2);
        entityManager.clear();

        assertThat(firstBatch).isEqualTo(2);
        assertThat(secondBatch).isEqualTo(1);
        assertThat(thirdBatch).isZero();
        Optional<WorkflowStepReceipt> fresh = store.findByLogicalOperationId("catalog-fresh-1");
        assertThat(fresh).isPresent();
    }

    private static WorkflowStepReceipt receipt(String logicalOperationId, Instant recordedAt) {
        return new WorkflowStepReceipt(
                logicalOperationId,
                "catalog.create-product-set",
                WorkflowPhase.FORWARD,
                WorkflowSignalOutcome.SUCCEEDED,
                "{\"productId\":\"prod-1\"}",
                WorkflowFailureClassification.UNCLASSIFIED,
                null,
                null,
                recordedAt
        );
    }

    @Configuration
    @EnableAutoConfiguration
    @EntityScan(basePackageClasses = CatalogWorkflowStepReceiptEntity.class)
    static class TestConfig {
    }
}
