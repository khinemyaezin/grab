package com.grab.workflow.infrastructure.participant;

import io.workflow.domain.participant.receipt.WorkflowStepReceiptCleaner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkflowStepReceiptRetentionTest {

    @Mock
    private WorkflowStepReceiptCleaner receiptCleaner;

    @Mock
    private PlatformTransactionManager transactionManager;

    @Test
    void purgeExpired_configuredRetentionAndBatchSize_deletesInRequiresNewTransaction() {
        Instant now = Instant.parse("2026-12-07T12:00:00Z");
        Duration retention = Duration.ofDays(7);
        Instant expectedCutoff = now.minus(retention);
        Clock clock = Clock.fixed(now, ZoneOffset.UTC);

        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(new SimpleTransactionStatus());
        when(receiptCleaner.deleteRecordedBefore(expectedCutoff, 50)).thenReturn(3);

        WorkflowStepReceiptRetention job = new WorkflowStepReceiptRetention(
                "catalog",
                receiptCleaner,
                transactionManager,
                retention,
                50,
                clock
        );

        int deleted = job.purgeExpired();
        assertEquals(3, deleted);

        ArgumentCaptor<TransactionDefinition> definitionCaptor = ArgumentCaptor.forClass(TransactionDefinition.class);
        verify(transactionManager).getTransaction(definitionCaptor.capture());
        TransactionDefinition definition = definitionCaptor.getValue();
        assertEquals(TransactionDefinition.PROPAGATION_REQUIRES_NEW, definition.getPropagationBehavior());
        verify(transactionManager).commit(any(TransactionStatus.class));
        verify(receiptCleaner).deleteRecordedBefore(expectedCutoff, 50);
    }
}
