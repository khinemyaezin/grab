package com.catalog.adapter.persistence.adapter;

import com.catalog.adapter.persistence.exception.CatalogInfraError;
import com.catalog.adapter.persistence.exception.CatalogInfraException;
import com.catalog.domain.exception.CatalogDomainError;
import com.catalog.domain.exception.CatalogDomainValidationException;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.framework.support.PersistenceExecutor;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;

import java.util.Objects;
import java.util.function.Supplier;

public class CatalogPersistenceExecutor implements PersistenceExecutor {

    private static final Logger log = Loggers.getLogger(CatalogPersistenceExecutor.class);

    @Override
    public <T> T query(String resource, Supplier<T> operation) {
        try {
            return operation.get();
        } catch (DataAccessException ex) {
            log.error("Persistence query failure for resource={}: {}", resource, rootMessage(ex), ex);
            throw internal(resource, ex);
        }
    }

    @Override
    public <T> T command(String resource, Supplier<T> operation) {
        try {
            return operation.get();
        } catch (OptimisticLockingFailureException ex) {
            log.warn("Optimistic lock conflict for resource={}: {}", resource, rootMessage(ex), ex);
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.ConcurrentModification(resource, ""),
                    "Concurrent modification detected for " + resource + "."
            );
        } catch (DataIntegrityViolationException ex) {
            log.warn("Persistence conflict for resource={}: {}", resource, rootMessage(ex), ex);
            throw conflict(resource, ex);
        } catch (DataAccessException ex) {
            log.error("Persistence command failure for resource={}: {}", resource, rootMessage(ex), ex);
            throw internal(resource, ex);
        }
    }

    @Override
    public void command(String resource, Runnable operation) {
        command(resource, () -> {
            operation.run();
            return null;
        });
    }

    private CatalogInfraException conflict(String resource, Exception ex) {
        return new CatalogInfraException(
                new CatalogInfraError.PersistenceConflict(resource, rootMessage(ex)),
                "Persistence conflict for " + resource + ".",
                ex
        );
    }

    private CatalogInfraException internal(String resource, Exception ex) {
        return new CatalogInfraException(
                new CatalogInfraError.PersistenceInternal(resource, rootMessage(ex)),
                "Persistence failure for " + resource + ".",
                ex
        );
    }

    private String rootMessage(Throwable t) {
        Throwable c = t;
        while (c.getCause() != null) c = c.getCause();
        return Objects.toString(c.getMessage(), "unknown");
    }
}
