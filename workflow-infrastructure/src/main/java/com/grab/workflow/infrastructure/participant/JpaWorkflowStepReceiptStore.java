package com.grab.workflow.infrastructure.participant;

import io.workflow.domain.participant.receipt.WorkflowStepReceipt;
import io.workflow.domain.participant.receipt.WorkflowStepReceiptCleaner;
import io.workflow.domain.participant.receipt.WorkflowStepReceiptRepository;
import jakarta.persistence.EntityExistsException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import jakarta.persistence.TypedQuery;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

public final class JpaWorkflowStepReceiptStore<E extends JpaWorkflowStepReceiptEntity>
        implements WorkflowStepReceiptRepository, WorkflowStepReceiptCleaner {

    private final EntityManager entityManager;
    private final Class<E> entityClass;
    private final Function<WorkflowStepReceipt, E> factory;

    public JpaWorkflowStepReceiptStore(
            EntityManager entityManager,
            Class<E> entityClass,
            Function<WorkflowStepReceipt, E> factory
    ) {
        this.entityManager = Objects.requireNonNull(entityManager, "entityManager");
        this.entityClass = Objects.requireNonNull(entityClass, "entityClass");
        this.factory = Objects.requireNonNull(factory, "factory");
    }

    @Override
    public Optional<WorkflowStepReceipt> findByLogicalOperationId(String logicalOperationId) {
        Objects.requireNonNull(logicalOperationId, "logicalOperationId");
        E entity = entityManager.find(entityClass, logicalOperationId);
        if (entity == null) {
            return Optional.empty();
        }
        return Optional.of(entity.toReceipt());
    }

    @Override
    public boolean saveIfAbsent(WorkflowStepReceipt receipt) {
        Objects.requireNonNull(receipt, "receipt");
        E existing = entityManager.find(entityClass, receipt.logicalOperationId());
        if (existing != null) {
            return false;
        }
        E entity = factory.apply(receipt);
        try {
            entityManager.persist(entity);
            entityManager.flush();
            return true;
        } catch (EntityExistsException | DataIntegrityViolationException exception) {
            return false;
        } catch (PersistenceException exception) {
            if (isConstraintViolation(exception)) {
                return false;
            }
            throw exception;
        }
    }

    @Override
    public int deleteRecordedBefore(Instant cutoff, int batchSize) {
        Objects.requireNonNull(cutoff, "cutoff");
        if (batchSize < 1) {
            throw new IllegalArgumentException("batchSize must be positive");
        }
        String entityName = entityClass.getSimpleName();
        String selectJpql = "select r from " + entityName + " r where r.recordedAt < :cutoff order by r.recordedAt asc";
        TypedQuery<E> query = entityManager.createQuery(selectJpql, entityClass);
        query.setParameter("cutoff", cutoff);
        query.setMaxResults(batchSize);
        List<E> expired = query.getResultList();
        for (E entity : expired) {
            entityManager.remove(entity);
        }
        entityManager.flush();
        return expired.size();
    }

    private static boolean isConstraintViolation(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            String simpleName = current.getClass().getSimpleName();
            if (simpleName.contains("ConstraintViolation")) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
